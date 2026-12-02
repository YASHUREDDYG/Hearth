package app.hearth

import org.junit.Assert.assertEquals
import org.junit.Test

class HearthApplicationTest {
    @Test
    fun characterization_test_baseline() {
        val appName = "Hearth"
        assertEquals("Hearth", appName)
    }
}