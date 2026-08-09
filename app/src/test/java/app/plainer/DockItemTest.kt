package app.plainer

import app.plainer.settings.BuiltinAction
import app.plainer.settings.DockItem
import org.junit.Assert.assertEquals
import org.junit.Test

class DockItemTest {

    @Test
    fun `default dock survives an encode decode round trip`() {
        val encoded = DockItem.encodeList(DockItem.DEFAULT_DOCK)
        assertEquals(DockItem.DEFAULT_DOCK, DockItem.decodeList(encoded))
    }

    @Test
    fun `app shortcuts keep their package and activity`() {
        val dock = listOf(
            DockItem.Shortcut("com.spotify.music", "com.spotify.music.MainActivity"),
            DockItem.Shortcut("com.waze", null),
            DockItem.Builtin(BuiltinAction.PLAY_PAUSE),
        )
        assertEquals(dock, DockItem.decodeList(DockItem.encodeList(dock)))
    }

    @Test
    fun `corrupt preferences fall back to the default dock`() {
        assertEquals(DockItem.DEFAULT_DOCK, DockItem.decodeList("not json at all"))
    }

    @Test
    fun `entries with an unknown type are dropped rather than crashing`() {
        val encoded = """[{"type":"builtin","action":"SETTINGS"},{"type":"wormhole"}]"""
        assertEquals(listOf(DockItem.Builtin(BuiltinAction.SETTINGS)), DockItem.decodeList(encoded))
    }

    @Test
    fun `a builtin action removed in a future version is skipped`() {
        val encoded = """[{"type":"builtin","action":"TELEPORT"},{"type":"builtin","action":"APPS"}]"""
        assertEquals(listOf(DockItem.Builtin(BuiltinAction.APPS)), DockItem.decodeList(encoded))
    }
}
