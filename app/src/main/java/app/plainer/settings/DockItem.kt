package app.plainer.settings

import org.json.JSONArray
import org.json.JSONObject

/** Actions Plainer handles itself, rather than by launching another app. */
enum class BuiltinAction {
    SETTINGS,
    PHONE,
    MEDIA,
    NAVIGATION,
    EQUALIZER,
    APPS,
    PLAY_PAUSE,
}

/** One circular button on the bottom dock. */
sealed interface DockItem {

    data class Builtin(val action: BuiltinAction) : DockItem

    data class Shortcut(
        val packageName: String,
        val activityName: String? = null,
    ) : DockItem

    companion object {
        val DEFAULT_DOCK: List<DockItem> = listOf(
            Builtin(BuiltinAction.SETTINGS),
            Builtin(BuiltinAction.PHONE),
            Builtin(BuiltinAction.MEDIA),
            Builtin(BuiltinAction.NAVIGATION),
            Builtin(BuiltinAction.EQUALIZER),
            Builtin(BuiltinAction.APPS),
            Builtin(BuiltinAction.PLAY_PAUSE),
        )

        /** Hand-rolled JSON so the app carries no serialization dependency. */
        fun encodeList(items: List<DockItem>): String {
            val array = JSONArray()
            items.forEach { item ->
                val json = JSONObject()
                when (item) {
                    is Builtin -> {
                        json.put("type", "builtin")
                        json.put("action", item.action.name)
                    }

                    is Shortcut -> {
                        json.put("type", "app")
                        json.put("package", item.packageName)
                        item.activityName?.let { json.put("activity", it) }
                    }
                }
                array.put(json)
            }
            return array.toString()
        }

        fun decodeList(encoded: String): List<DockItem> = runCatching {
            val array = JSONArray(encoded)
            (0 until array.length()).mapNotNull { index ->
                val json = array.getJSONObject(index)
                when (json.optString("type")) {
                    "builtin" -> runCatching { Builtin(BuiltinAction.valueOf(json.getString("action"))) }.getOrNull()
                    "app" -> Shortcut(
                        packageName = json.getString("package"),
                        activityName = json.optString("activity").ifEmpty { null },
                    )

                    else -> null
                }
            }
        }.getOrDefault(DEFAULT_DOCK)
    }
}
