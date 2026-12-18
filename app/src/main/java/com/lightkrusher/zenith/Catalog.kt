package com.lightkrusher.zenith

import android.content.Context
import org.json.JSONObject

data class ZenithGroup(val id: Int, val icon: String, val name: String)
data class ZenithFeature(val key: String, val group: Int, val icon: String, val name: String, val desc: String)
data class ZenithTool(val id: String, val icon: String, val name: String, val desc: String)
data class ZenithCatalog(val groups: List<ZenithGroup>, val features: List<ZenithFeature>, val tools: List<ZenithTool>)

object Catalog {
    private val cache = HashMap<String, ZenithCatalog>()

    fun load(context: Context, lang: String): ZenithCatalog {
        cache[lang]?.let { return it }
        val json = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)

        val groups = ArrayList<ZenithGroup>()
        val ga = root.getJSONArray("groups")
        for (i in 0 until ga.length()) {
            val o = ga.getJSONObject(i)
            groups.add(ZenithGroup(o.getInt("id"), icon(o.optString("icon"), "ic_module"), pick(o, "names", lang)))
        }

        val features = ArrayList<ZenithFeature>()
        val fa = root.getJSONArray("features")
        for (i in 0 until fa.length()) {
            val o = fa.getJSONObject(i)
            features.add(
                ZenithFeature(
                    o.getString("key"),
                    o.getInt("group"),
                    icon(o.optString("icon"), "ic_bolt"),
                    pick(o, "names", lang),
                    pick(o, "descs", lang)
                )
            )
        }

        val tools = ArrayList<ZenithTool>()
        val ta = root.getJSONArray("tools")
        for (i in 0 until ta.length()) {
            val o = ta.getJSONObject(i)
            tools.add(
                ZenithTool(
                    o.getString("id"),
                    icon(o.optString("icon"), "ic_tools"),
                    pick(o, "names", lang),
                    pick(o, "descs", lang)
                )
            )
        }

        val catalog = ZenithCatalog(groups, features, tools)
        cache[lang] = catalog
        return catalog
    }

    private fun icon(value: String, fallback: String): String {
        val v = value.trim()
        return if (v.startsWith("ic_")) v else fallback
    }

    private fun pick(obj: JSONObject, field: String, lang: String): String {
        val o = obj.optJSONObject(field) ?: return ""
        val value = o.optString(lang, "")
        return if (value.isBlank()) o.optString("en", "") else value
    }
}
