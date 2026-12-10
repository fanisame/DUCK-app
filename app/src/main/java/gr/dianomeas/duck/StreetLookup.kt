package gr.dianomeas.duck

import android.content.Context
import org.json.JSONObject

object StreetLookup {
    private var data: Map<String, List<String>>? = null
    
    fun load(ctx: Context) {
        if (data != null) return
        try {
            val json = ctx.assets.open("streets_by_zip.json").bufferedReader().use { it.readText() }
            val obj = JSONObject(json)
            val map = mutableMapOf<String, List<String>>()
            obj.keys().forEach { zip ->
                val arr = obj.getJSONArray(zip)
                val list = (0 until arr.length()).map { arr.getString(it) }
                map[zip] = list
            }
            data = map
        } catch (e: Exception) {
            data = emptyMap()
        }
    }
    
    fun allZips(): List<String> = data?.keys?.sorted() ?: emptyList()

    fun streetsFor(zip: String): List<String> {
        return data?.get(zip.trim()) ?: emptyList()
    }
}
