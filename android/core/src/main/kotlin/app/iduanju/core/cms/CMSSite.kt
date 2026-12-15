package app.iduanju.core.cms

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

data class CMSCategory(val id: String, val name: String, val isRank: Boolean = false, val group: String? = null, val isHome: Boolean = false)

/**
 * Legacy 苹果 CMS site record. The standalone CMS provider was removed in v1.0.34; this type only remains so
 * TVBoxStore can migrate sites that older versions imported from TVBox configs.
 */
data class CMSSite(
    val key: String, val name: String, val api: String,
    val adult: Boolean = false, val enabled: Boolean = true,
    val categories: List<CMSCategory> = emptyList(), val origin: String = "manual",
) {
    fun toJSON(): JSONObject = JSONObject().put("key", key).put("name", name).put("api", api).put("adult", adult).put("enabled", enabled)
        .put("origin", origin).put("categories", JSONArray(categories.map { JSONObject().put("id", it.id).put("name", it.name) }))

    companion object {
        fun key(api: String): String = MessageDigest.getInstance("MD5").digest(api.toByteArray()).joinToString("") { "%02x".format(it) }.take(10)
        fun fromJSON(o: JSONObject) = CMSSite(
            o.optString("key"), o.optString("name"), o.optString("api"), o.optBoolean("adult"), o.optBoolean("enabled", true),
            (0 until (o.optJSONArray("categories")?.length() ?: 0)).map { o.getJSONArray("categories").getJSONObject(it).let { c -> CMSCategory(c.optString("id"), c.optString("name")) } },
            o.optString("origin", "manual"),
        )
    }
}
