package com.jarvis.assistant.ui

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.jarvis.assistant.LicenseStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class LicenseActivity : AppCompatActivity() {
    private val http = OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build()
    private lateinit var input: TextInputEditText
    private lateinit var field: TextInputLayout
    private lateinit var action: MaterialButton
    private lateinit var freeButton: MaterialButton
    private lateinit var status: TextView
    private lateinit var progress: CircularProgressIndicator
    private lateinit var root: FrameLayout
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var buttonStartX = 0f
    private var buttonStartY = 0f
    private var dragged = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = FrameLayout(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(26), dp(30), dp(26), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 14, 29), Color.rgb(20, 27, 48), Color.rgb(7, 12, 24)),
            )
        }
        val reactor = ArcReactorView(this).apply { mode = ArcReactorView.Mode.IDLE; animate = true }
        content.addView(reactor, LinearLayout.LayoutParams(dp(116), dp(116)).apply { bottomMargin = dp(22) })
        content.addView(TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 29f
            letterSpacing = .18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
        }, match(WRAP).apply { bottomMargin = dp(7) })
        content.addView(TextView(this).apply {
            text = "YOUR PERSONAL AI, READY TO ACTIVATE"
            textSize = 10f
            letterSpacing = .13f
            setTextColor(Color.rgb(139, 164, 205))
            gravity = Gravity.CENTER
        }, match(WRAP).apply { bottomMargin = dp(34) })
        field = TextInputLayout(this).apply {
            hint = "License Key"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxBackgroundColor(Color.TRANSPARENT)
            setBoxCornerRadii(dp(15).toFloat(), dp(15).toFloat(), dp(15).toFloat(), dp(15).toFloat())
            setBoxStrokeColor(Color.rgb(95, 145, 220))
        }
        input = TextInputEditText(this).apply {
            isSingleLine = true
            textSize = 16f
            setTextColor(Color.WHITE)
            hint = "Enter your license key"
            setPadding(dp(14), dp(16), dp(14), dp(16))
        }
        field.addView(input)
        content.addView(field, match(WRAP).apply { bottomMargin = dp(14) })
        action = MaterialButton(this).apply {
            text = "ACTIVATE JARVIS"
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(15)
            setTextColor(Color.rgb(8, 15, 29))
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(130, 184, 255))
            setOnClickListener { activate(input.text?.toString().orEmpty()) }
        }
        content.addView(action, match(dp(56)).apply { bottomMargin = dp(8) })
        freeButton = MaterialButton(this).apply {
            text = "START FREE DAILY ACCESS"
            isAllCaps = false
            textSize = 13f
            cornerRadius = dp(15)
            setTextColor(Color.rgb(142, 219, 255))
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(22, 43, 68))
            setOnClickListener { startFreeSession() }
        }
        content.addView(freeButton, match(dp(50)).apply { bottomMargin = dp(8) })
        progress = CircularProgressIndicator(this).apply {
            isIndeterminate = true
            visibility = View.GONE
            indicatorSize = dp(28)
            trackThickness = dp(3)
        }
        content.addView(progress, LinearLayout.LayoutParams(dp(36), dp(36)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(8)
        })
        status = TextView(this).apply {
            text = "24-hour licenses and owner access supported"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(160, 176, 204))
            setPadding(0, dp(12), 0, 0)
        }
        content.addView(status, match(WRAP))
        content.addView(TextView(this).apply {
            text = "SECURE DEVICE ACTIVATION  •  JARVIS AI"
            textSize = 10f
            letterSpacing = .08f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(92, 111, 145))
        }, LinearLayout.LayoutParams(-1, 0, 1f).apply { gravity = Gravity.BOTTOM })
        root.addView(content, FrameLayout.LayoutParams(-1, -1))

        val admin = MaterialButton(this).apply {
            text = "ADMIN"
            isAllCaps = false
            textSize = 12f
            cornerRadius = dp(24)
            elevation = dp(10).toFloat()
            setTextColor(Color.WHITE)
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(43, 102, 173))
            contentDescription = "Floating Admin Panel. Drag to move."
        }
        val adminParams = FrameLayout.LayoutParams(dp(92), dp(48), Gravity.TOP or Gravity.END).apply {
            topMargin = dp(18)
            marginEnd = dp(16)
        }
        root.addView(admin, adminParams)
        ObjectAnimator.ofPropertyValuesHolder(
            admin,
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.055f),
            android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.055f),
        ).apply {
            duration = 1050L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        admin.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = event.rawX
                    dragStartY = event.rawY
                    buttonStartX = adminParams.rightMargin.toFloat()
                    buttonStartY = adminParams.topMargin.toFloat()
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - dragStartX
                    val dy = event.rawY - dragStartY
                    if (abs(dx) > dp(5) || abs(dy) > dp(5)) dragged = true
                    if (dragged) {
                        adminParams.gravity = Gravity.TOP or Gravity.END
                        adminParams.rightMargin = (buttonStartX - dx).toInt().coerceAtLeast(dp(4))
                        adminParams.topMargin = (buttonStartY + dy).toInt().coerceIn(dp(4), (root.height - view.height - dp(4)).coerceAtLeast(dp(4)))
                        view.layoutParams = adminParams
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) showAdminLogin()
                    view.performClick()
                    true
                }
                else -> true
            }
        }
        setContentView(root)
        content.alpha = 0f
        content.translationY = dp(18).toFloat()
        content.animate().alpha(1f).translationY(0f).setDuration(650).setInterpolator(OvershootInterpolator(.7f)).start()
    }

    private fun showAdminLogin() {
        val keyInput = EditText(this).apply {
            hint = "Admin Key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
        }
        val wrap = LinearLayout(this).apply { setPadding(dp(24), dp(8), dp(24), 0); addView(keyInput, match(dp(54))) }
        AlertDialog.Builder(this)
            .setTitle("Admin Panel")
            .setMessage("Enter the administrator key to activate unlimited access.")
            .setView(wrap)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Activate") { _, _ -> activate(keyInput.text?.toString().orEmpty(), adminRequest = true) }
            .show()
    }

    private fun activate(rawKey: String, adminRequest: Boolean = false) {
        val key = rawKey.trim()
        if (key.isBlank()) {
            if (adminRequest) status.text = "Admin Key डालें" else field.error = "अपनी License Key डालें"
            return
        }
        field.error = null
        setBusy(true)
        status.text = "सर्वर से सुरक्षित जाँच हो रही है…"
        Thread {
            try {
                val body = JSONObject().put("licenseKey", key).put("deviceId", LicenseStore.deviceId(this))
                    .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val req = Request.Builder()
                    .url("https://jarvis-license-portal-production.up.railway.app/v1/activate")
                    .post(body).build()
                http.newCall(req).execute().use { res ->
                    val json = res.body?.string()?.let(::JSONObject) ?: JSONObject()
                    if (!res.isSuccessful) throw IOException(errorText(json.optString("error")))
                    val token = json.optString("token")
                    val plan = json.optString("plan", "normal")
                    if (token.isBlank() || plan !in setOf("free", "admin")) {
                        throw IOException("सर्वर ने मान्य लाइसेंस नहीं लौटाया।")
                    }
                    if (adminRequest && plan != "admin") throw IOException("यह Admin Key नहीं है।")
                    LicenseStore.save(this, token, plan, json.optInt("credits", -1).takeIf { it >= 0 })
                    runOnUiThread {
                        status.text = if (plan == "admin") "ADMIN ACCESS ACTIVE · UNLIMITED" else "LICENSE ACTIVE · 24 HOURS"
                        startActivity(android.content.Intent(this, MainActivity::class.java).addFlags(
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
                        ))
                        finish()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = e.message ?: "Activation failed"
                    setBusy(false)
                }
            }
        }.apply { name = "jarvis-license-activation"; isDaemon = true }.start()
    }

    private fun startFreeSession() {
        setBusy(true)
        status.text = "500 daily credits के साथ free session शुरू हो रहा है…"
        Thread {
            try {
                val payload = JSONObject().put("deviceId", LicenseStore.deviceId(this)).toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url("https://jarvis-license-portal-production.up.railway.app/v1/session")
                    .post(payload).build()
                http.newCall(request).execute().use { response ->
                    val json = response.body?.string()?.let(::JSONObject) ?: JSONObject()
                    if (!response.isSuccessful) throw IOException("Free session शुरू नहीं हो पाया।")
                    LicenseStore.save(this, json.getString("token"), "free", json.optInt("credits", 500))
                    runOnUiThread {
                        status.text = "FREE ACCESS ACTIVE · 500 DAILY CREDITS"
                        startActivity(android.content.Intent(this, MainActivity::class.java).addFlags(
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK,
                        ))
                        finish()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = e.message ?: "Connection failed"; setBusy(false) }
            }
        }.apply { name = "jarvis-free-session"; isDaemon = true }.start()
    }

    private fun errorText(code: String) = when (code) {
        "invalid_or_expired_key" -> "यह Key गलत है या इसकी 24 घंटे की अवधि समाप्त हो गई।"
        "key_already_bound_to_another_device" -> "यह License किसी दूसरे फोन से जुड़ा हुआ है।"
        "invalid_request" -> "Device पहचान मान्य नहीं है।"
        else -> "License verify नहीं हुआ: $code"
    }

    private fun setBusy(b: Boolean) {
        action.isEnabled = !b
        freeButton.isEnabled = !b
        input.isEnabled = !b
        progress.visibility = if (b) View.VISIBLE else View.GONE
        action.text = if (b) "VERIFYING…" else "ACTIVATE JARVIS"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun match(h: Int) = LinearLayout.LayoutParams(-1, h)
    companion object { private const val WRAP = -2 }
}
