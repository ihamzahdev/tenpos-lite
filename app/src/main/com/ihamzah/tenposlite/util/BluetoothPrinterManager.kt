package com.ihamzah.tenposlite.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

data class PairedPrinterDevice(
    val name: String,
    val address: String
)

data class BluetoothConnectionState(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val printerName: String? = null,
    val printerAddress: String? = null,
    val lastError: String? = null
)

/**
 * Manages Bluetooth Classic SPP thermal printer connections (e.g. RPP02N, Xprinter, EPPOS, Iware)
 * with chunked ESC/POS streaming and RawBT fallback for Android.
 */
object BluetoothPrinterManager {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val CHUNK_SIZE_BYTES = 64
    private const val CHUNK_DELAY_MS = 20L

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    private val _connectionState = MutableStateFlow(BluetoothConnectionState())
    val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyArray()
        }
    }

    fun hasBluetoothPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun isBluetoothAvailable(context: Context): Boolean = getAdapter(context) != null

    fun isBluetoothEnabled(context: Context): Boolean = getAdapter(context)?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun listPairedDevices(context: Context): Result<List<PairedPrinterDevice>> {
        if (!hasBluetoothPermission(context)) {
            return Result.failure(SecurityException("Izin Bluetooth belum diberikan."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Perangkat ini tidak mendukung Bluetooth."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth mati. Aktifkan Bluetooth terlebih dahulu."))
        }
        return try {
            val devices = adapter.bondedDevices
                ?.map { dev ->
                    PairedPrinterDevice(
                        name = dev.name?.takeIf { it.isNotBlank() } ?: "Printer Bluetooth",
                        address = dev.address
                    )
                }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
            Result.success(devices)
        } catch (e: SecurityException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(context: Context, device: PairedPrinterDevice): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!hasBluetoothPermission(context)) {
                val err = "Izin Bluetooth belum diberikan."
                _connectionState.value = BluetoothConnectionState(lastError = err)
                return@withContext Result.failure(SecurityException(err))
            }
            val adapter = getAdapter(context)
                ?: return@withContext Result.failure(IllegalStateException("Bluetooth tidak tersedia."))
            if (!adapter.isEnabled) {
                return@withContext Result.failure(IllegalStateException("Bluetooth belum aktif."))
            }

            disconnectInternal()
            _connectionState.value = BluetoothConnectionState(
                isConnecting = true,
                printerName = device.name,
                printerAddress = device.address
            )

            try {
                adapter.cancelDiscovery()
                val btDevice: BluetoothDevice = adapter.getRemoteDevice(device.address)
                val newSocket = btDevice.createRfcommSocketToServiceRecord(SPP_UUID)
                newSocket.connect()
                socket = newSocket
                outputStream = newSocket.outputStream
                _connectionState.value = BluetoothConnectionState(
                    isConnected = true,
                    isConnecting = false,
                    printerName = device.name,
                    printerAddress = device.address
                )
                Result.success(Unit)
            } catch (e: Exception) {
                disconnectInternal()
                val msg = "Gagal terhubung ke ${device.name}. Pastikan printer menyala & dalam jangkauan."
                _connectionState.value = BluetoothConnectionState(lastError = msg)
                Result.failure(IOException(msg, e))
            }
        }

    fun disconnect() {
        disconnectInternal()
        _connectionState.value = BluetoothConnectionState()
    }

    private fun disconnectInternal() {
        try {
            outputStream?.close()
        } catch (_: Exception) {
        }
        try {
            socket?.close()
        } catch (_: Exception) {
        }
        outputStream = null
        socket = null
    }

    /**
     * Streams ESC/POS bytes in chunks (64 bytes, 20ms pause) so the thermal printer
     * Bluetooth buffer does not overflow or truncate receipts.
     */
    suspend fun sendEscPosChunked(
        context: Context,
        escPosBytes: ByteArray,
        fallbackAddress: String? = null,
        fallbackName: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        // Attempt reconnect if socket dropped and we have a saved printer address
        if (outputStream == null || socket?.isConnected != true) {
            if (!fallbackAddress.isNullOrBlank()) {
                val reconnect = connect(
                    context,
                    PairedPrinterDevice(fallbackName ?: "Printer Bluetooth", fallbackAddress)
                )
                if (reconnect.isFailure) {
                    return@withContext reconnect
                }
            } else {
                return@withContext Result.failure(IllegalStateException("Printer Bluetooth belum terhubung."))
            }
        }

        val stream = outputStream
            ?: return@withContext Result.failure(IllegalStateException("Koneksi printer terputus."))

        return@withContext try {
            var offset = 0
            while (offset < escPosBytes.size) {
                val end = (offset + CHUNK_SIZE_BYTES).coerceAtMost(escPosBytes.size)
                stream.write(escPosBytes, offset, end - offset)
                stream.flush()
                offset = end
                if (offset < escPosBytes.size) {
                    delay(CHUNK_DELAY_MS)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            disconnectInternal()
            _connectionState.value = BluetoothConnectionState(lastError = "Koneksi printer terputus saat mencetak.")
            Result.failure(e)
        }
    }

    /**
     * Opens the RawBT Android print service intent using rawbt:base64,<ESC/POS bytes>.
     */
    fun printViaRawBt(context: Context, escPosBytes: ByteArray, onError: (String) -> Unit) {
        val b64 = Base64.encodeToString(escPosBytes, Base64.NO_WRAP)
        val uri = Uri.parse("rawbt:base64,$b64")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            onError("Aplikasi RawBT belum terpasang. Instal RawBT atau gunakan Cetak via Sistem HP.")
        }
    }
}
