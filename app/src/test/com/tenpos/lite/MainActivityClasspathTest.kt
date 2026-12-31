package com.tenpos.lite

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
        assertNotNull(Class.forName("com.tenpos.lite.MainActivity"))
        assertNotNull(Class.forName("com.tenpos.lite.TenPosApplication"))
        assertNotNull(Class.forName("com.tenpos.lite.data.TenPosDatabase"))
        assertNotNull(Class.forName("com.tenpos.lite.data.TenPosRepository"))
        assertNotNull(Class.forName("com.tenpos.lite.viewmodel.TenPosViewModel"))
    }
}
