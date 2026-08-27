package nullengine.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppModuleTest {

    @Test
    fun testSystemAreaEnum() {
        assertEquals(4, SystemArea.entries.size)
        assertEquals("AI", SystemArea.AI.title)
        assertEquals("Automations", SystemArea.AUTOMATIONS.title)
        assertEquals("Extensions", SystemArea.EXTENSIONS.title)
        assertEquals("Control", SystemArea.CONTROL.title)
    }
}
