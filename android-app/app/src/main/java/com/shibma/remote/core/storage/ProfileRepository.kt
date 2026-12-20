package com.shibma.remote.core.storage

import android.content.Context
import com.shibma.remote.core.model.DeviceIconType
import com.shibma.remote.core.model.TransportType
import com.shibma.remote.core.model.TvProfile
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists multiple saved TV profiles and the active TV ID in SharedPreferences JSON.
 */
class ProfileRepository(context: Context) {
    private val prefs = context.getSharedPreferences("shibma_remote_profiles", Context.MODE_PRIVATE)

    fun loadProfiles(): List<TvProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return defaultProfiles()
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<TvProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val customMap = mutableMapOf<String, String>()
                obj.optJSONObject("customProntoCodes")?.let { mapObj ->
                    val keys = mapObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        customMap[k] = mapObj.optString(k, "")
                    }
                }
                out += TvProfile(
                    id = obj.optString("id"),
                    name = obj.optString("name", "My TV"),
                    brandId = obj.optString("brandId", "generic"),
                    iconType = runCatching { DeviceIconType.valueOf(obj.optString("iconType")) }
                        .getOrDefault(DeviceIconType.TV),
                    transport = runCatching { TransportType.valueOf(obj.optString("transport")) }
                        .getOrDefault(TransportType.ATV_V2),
                    host = obj.optString("host", ""),
                    atvPairingPort = obj.optInt("atvPairingPort", 6467),
                    atvRemotePort = obj.optInt("atvRemotePort", 6466),
                    atvPaired = obj.optBoolean("atvPaired", false),
                    atvServerCertSha256 = obj.optString("atvServerCertSha256", ""),
                    adbPort = obj.optInt("adbPort", 5555),
                    btMac = obj.optString("btMac", ""),
                    btName = obj.optString("btName", ""),
                    irBrandId = obj.optString("irBrandId", "samsung"),
                    irCodeSetId = obj.optString("irCodeSetId", "samsung_necx2_1"),
                    irPowerFallback = obj.optBoolean("irPowerFallback", false),
                    shibmaBridgeEnabled = obj.optBoolean("shibmaBridgeEnabled", false),
                    shibmaBridgePort = obj.optInt("shibmaBridgePort", 5566),
                    customProntoCodes = customMap
                )
            }
            if (out.isEmpty()) defaultProfiles() else out
        }.getOrDefault(defaultProfiles())
    }

    fun loadActiveId(fallbackId: String): String =
        prefs.getString(KEY_ACTIVE_ID, fallbackId) ?: fallbackId

    fun saveProfiles(profiles: List<TvProfile>, activeId: String) {
        val arr = JSONArray()
        for (p in profiles) {
            val customObj = JSONObject()
            p.customProntoCodes.forEach { (k, v) -> customObj.put(k, v) }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("brandId", p.brandId)
                    .put("iconType", p.iconType.name)
                    .put("transport", p.transport.name)
                    .put("host", p.host)
                    .put("atvPairingPort", p.atvPairingPort)
                    .put("atvRemotePort", p.atvRemotePort)
                    .put("atvPaired", p.atvPaired)
                    .put("atvServerCertSha256", p.atvServerCertSha256)
                    .put("adbPort", p.adbPort)
                    .put("btMac", p.btMac)
                    .put("btName", p.btName)
                    .put("irBrandId", p.irBrandId)
                    .put("irCodeSetId", p.irCodeSetId)
                    .put("irPowerFallback", p.irPowerFallback)
                    .put("shibmaBridgeEnabled", p.shibmaBridgeEnabled)
                    .put("shibmaBridgePort", p.shibmaBridgePort)
                    .put("customProntoCodes", customObj)
            )
        }
        prefs.edit()
            .putString(KEY_PROFILES, arr.toString())
            .putString(KEY_ACTIVE_ID, activeId)
            .apply()
    }

    private fun defaultProfiles(): List<TvProfile> = listOf(
        TvProfile(
            id = "default_living_room",
            name = "Living Room TV",
            brandId = "generic",
            iconType = DeviceIconType.TV,
            transport = TransportType.ATV_V2,
            irBrandId = "samsung",
            irCodeSetId = "samsung_necx2_1"
        )
    )

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_ACTIVE_ID = "active_profile_id"
    }
}
