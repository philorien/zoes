package app.zoes.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarPlacesTest {
    @Test
    fun `a scratch folder is one directly in Zoes' sessions folder`() {
        assertTrue(HomeList.isScratch("/home/a/.zoes/sessions/calm-otter"))
        assertTrue(HomeList.isScratch("/home/a/.anywhere/sessions/x"))
        assertFalse(HomeList.isScratch("/home/a/.zoes/sessions/"))
        assertFalse(HomeList.isScratch("/home/a/.zoes/sessions/x/y"))
        assertFalse(HomeList.isScratch("/home/a/sessions/x"))
    }
}
