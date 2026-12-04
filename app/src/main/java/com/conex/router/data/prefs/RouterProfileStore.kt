package com.conex.router.data.prefs

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.conex.router.data.ssh.RouterSshConfig
import org.json.JSONArray
import org.json.JSONObject

data class RouterProfile(
    val id: String,
    val label: String,
    val host: String,
    val port: Int = 22,
    val username: String = "root",
    val password: String? = null,
    val privateKeyPem: String? = null,
    val acceptUnknownHostKey: Boolean = true
) {
    fun toSshConfig(): RouterSshConfig = RouterSshConfig(
        host = host.trim(),
        port = port,
        username = username.trim().ifBlank { "root" },
        password = password,
        privateKeyPem = privateKeyPem,
        acceptUnknownHostKey = acceptUnknownHostKey
    )
}

class RouterProfileStore(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "conex_router_profiles_secure",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_GCM,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun getProfiles(): List<RouterProfile> {
        val raw = prefs.getString(KEY_PROFILES, "[]") ?: "[]"
        val arr = JSONArray(raw)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    RouterProfile(
                        id = obj.optString("id"),
                        label = obj.optString("label"),
                        host = obj.optString("host"),
                        port = obj.optInt("port", 22),
                        username = obj.optString("username", "root"),
                        password = obj.optString("password").ifBlank { null },
                        privateKeyPem = obj.optString("privateKeyPem").ifBlank { null },
                        acceptUnknownHostKey = obj.optBoolean("acceptUnknownHostKey", true)
                    )
                )
            }
        }
    }

    fun getActiveProfileId(): String? =
        prefs.getString(KEY_ACTIVE_ID, null)?.ifBlank { null }

    fun setActiveProfileId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_ID, id).apply()
    }

    fun upsertProfile(profile: RouterProfile, makeActive: Boolean = true) {
        val current = getProfiles().toMutableList()
        val idx = current.indexOfFirst { it.id == profile.id }
        if (idx >= 0) current[idx] = profile else current.add(profile)

        val arr = JSONArray()
        current.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("host", p.host)
                    put("port", p.port)
                    put("username", p.username)
                    put("password", p.password ?: "")
                    put("privateKeyPem", p.privateKeyPem ?: "")
                    put("acceptUnknownHostKey", p.acceptUnknownHostKey)
                }
            )
        }

        val editor = prefs.edit().putString(KEY_PROFILES, arr.toString())
        if (makeActive || getActiveProfileId() == null) {
            editor.putString(KEY_ACTIVE_ID, profile.id)
        }
        editor.apply()
    }

    fun deleteProfile(id: String) {
        val remaining = getProfiles().filterNot { it.id == id }
        val arr = JSONArray()
        remaining.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("label", p.label)
                    put("host", p.host)
                    put("port", p.port)
                    put("username", p.username)
                    put("password", p.password ?: "")
                    put("privateKeyPem", p.privateKeyPem ?: "")
                    put("acceptUnknownHostKey", p.acceptUnknownHostKey)
                }
            )
        }
        val editor = prefs.edit().putString(KEY_PROFILES, arr.toString())
        if (getActiveProfileId() == id) {
            editor.putString(KEY_ACTIVE_ID, remaining.firstOrNull()?.id ?: "")
        }
        editor.apply()
    }

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_ACTIVE_ID = "active_profile_id"
    }
}
