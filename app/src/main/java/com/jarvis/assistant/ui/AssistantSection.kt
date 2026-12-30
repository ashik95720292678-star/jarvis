package com.jarvis.assistant.ui

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import com.jarvis.assistant.R
import com.jarvis.assistant.Settings
import com.jarvis.assistant.ai.AiMode
import com.jarvis.assistant.contacts.PermissionActivity
import com.jarvis.assistant.memory.MemoryActivity

/** Online-first assistant settings. Local model controls are deliberately hidden in this build. */
object AssistantSection {
    fun attach(context: Context, settings: Settings, parent: ViewGroup): () -> Unit {
        val view = LayoutInflater.from(context).inflate(R.layout.view_assistant_section, parent, false)
        parent.addView(view)

        val modeChips = view.findViewById<ChipGroup>(R.id.aiModeChips)
        val modeHint = view.findViewById<TextView>(R.id.aiModeHint)
        modeChips.addChoice(context.getString(R.string.mode_online), AiMode.ONLINE.name)
        modeChips.select(AiMode.ONLINE.name)
        modeHint.setText(R.string.mode_online_hint)
        view.findViewById<View>(R.id.autoStartSwitch).visibility = View.GONE
        view.findViewById<View>(R.id.localStatus).visibility = View.GONE
        view.findViewById<View>(R.id.embeddedSwitch).visibility = View.GONE
        view.findViewById<View>(R.id.mobileDownloadSwitch).visibility = View.GONE
        view.findViewById<View>(R.id.runtimeStatus).visibility = View.GONE
        view.findViewById<View>(R.id.runtimeButton).visibility = View.GONE

        val langChips = view.findViewById<ChipGroup>(R.id.speechLangChips)
        val langHint = view.findViewById<TextView>(R.id.speechLangHint)
        langChips.addChoice(context.getString(R.string.lang_en), "en")
        langChips.addChoice(context.getString(R.string.lang_hi), "hi")
        langChips.select(settings.speechLanguage)
        langHint.setText(if (settings.speechLanguage == "hi") R.string.lang_hi_hint else R.string.lang_en_hint)
        langChips.setOnCheckedStateChangeListener { _, _ ->
            val lang = langChips.selectedTag ?: "hi"
            settings.speechLanguage = lang
            langHint.setText(if (lang == "hi") R.string.lang_hi_hint else R.string.lang_en_hint)
        }

        view.findViewById<MaterialSwitch>(R.id.confirmSwitch).apply {
            isChecked = settings.confirmSensitive
            setOnCheckedChangeListener { _, checked -> settings.confirmSensitive = checked }
        }
        view.findViewById<MaterialSwitch>(R.id.shareMemorySwitch).apply {
            isChecked = settings.shareMemoryWithCloud
            setOnCheckedChangeListener { _, checked -> settings.shareMemoryWithCloud = checked }
        }
        view.findViewById<MaterialSwitch>(R.id.rememberTasksSwitch).apply {
            isChecked = settings.rememberTasks
            setOnCheckedChangeListener { _, checked -> settings.rememberTasks = checked }
        }
        view.findViewById<MaterialButton>(R.id.permissionsButton).setOnClickListener {
            context.startActivity(PermissionActivity.intent(context))
        }
        view.findViewById<MaterialButton>(R.id.memoriesButton).setOnClickListener {
            context.startActivity(Intent(context, MemoryActivity::class.java))
        }
        view.alpha = 0f
        view.translationY = 12f
        view.animate().alpha(1f).translationY(0f).setDuration(360L).start()
        return { modeChips.select(AiMode.ONLINE.name) }
    }
}
