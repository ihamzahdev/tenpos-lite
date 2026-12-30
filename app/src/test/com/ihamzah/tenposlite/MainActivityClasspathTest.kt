package com.ihamzah.tenposlite

import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Penjaga regresi crash startup 1.1.1: source Kotlin pernah tidak terdaftar
 * sebagai source set AGP, sehingga CI hijau tetapi MainActivity tidak masuk
 * DEX dan aplikasi crash ClassNotFoundException saat dibuka.
 * Test ini gagal bila kelas inti aplikasi tidak terkompilasi ke classpath.
 */
class MainActivityClasspathTest {

    @Test
    fun coreApplicationClassesAreCompiledIntoClasspath() {
        assertNotNull(Class.forName("com.ihamzah.tenposlite.MainActivity"))
        assertNotNull(Class.forName("com.ihamzah.tenposlite.TenPosApplication"))
        assertNotNull(Class.forName("com.ihamzah.tenposlite.data.TenPosDatabase"))
        assertNotNull(Class.forName("com.ihamzah.tenposlite.data.TenPosRepository"))
        assertNotNull(Class.forName("com.ihamzah.tenposlite.viewmodel.TenPosViewModel"))
    }
}
