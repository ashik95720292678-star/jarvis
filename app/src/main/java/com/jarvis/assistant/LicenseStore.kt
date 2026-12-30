package com.jarvis.assistant

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

object LicenseStore {
    private const val PREFS = "jarvis_license"
    private const val DEVICE = "device_id"
    private const val TOKEN = "token"
    private const val PLAN = "plan"
    private const val CREDITS = "credits"
    private val http by lazy { OkHttpClient.Builder().callTimeout(18, TimeUnit.SECONDS).build() }

    data class CreditResult(val allowed: Boolean, val credits: Int?, val unlimited: Boolean, val message: String? = null)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun deviceId(c: Context): String = prefs(c).getString(DEVICE, null)
        ?: UUID.randomUUID().toString().also { prefs(c).edit().putString(DEVICE, it).apply() }
    fun token(c: Context) = prefs(c).getString(TOKEN, "").orEmpty()
    fun plan(c: Context) = prefs(c).getString(PLAN, "").orEmpty()
    fun credits(c: Context) = prefs(c).getInt(CREDITS, 500)
    fun isActivated(c: Context) = token(c).isNotBlank()

    fun save(c: Context, token: String, plan: String, credits: Int? = null) {
        val editor = prefs(c).edit().putString(TOKEN, token).putString(PLAN, plan)
        if (credits != null) editor.putInt(CREDITS, credits)
        editor.apply()
    }

    /** Charge the server-side daily allowance once for each model-backed task. */
    fun consume(c: Context): CreditResult {
        val t = token(c)
        if (t.isBlank()) return CreditResult(false, null, false, "License session missing. Activate JARVIS again.")
        return try {
            val body = "{}".toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url("https://jarvis-license-portal-production.up.railway.app/v1/consume")
                .header("Authorization", "Bearer $t")
                .post(body).build()
            http.newCall(request).execute().use { response ->
                val data = response.body?.string()?.let(::JSONObject) ?: JSONObject()
                if (!response.isSuccessful) {
                    val message = if (data.optString("error") == "daily_credits_exhausted")
                        "आज के 500 credits खत्म हो गए। कल फिर इस्तेमाल करें।"
                    else "License session expired. Please activate JARVIS again."
                    return CreditResult(false, data.optInt("credits", -1).takeIf { it >= 0 }, false, message)
                }
                val unlimited = data.optBoolean("unlimited")
                val remaining = data.optInt("credits", -1).takeIf { it >= 0 }
                if (remaining != null) prefs(c).edit().putInt(CREDITS, remaining).apply()
                CreditResult(true, remaining, unlimited)
            }
        } catch (e: Exception) {
            CreditResult(false, null, false, "Credit server unavailable. Check internet and try again.")
        }
    }
}
