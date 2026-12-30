package com.jarvis.assistant.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import com.jarvis.assistant.LicenseStore
import com.jarvis.assistant.R
import com.jarvis.assistant.Settings
import com.jarvis.assistant.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var ui: ActivityMainBinding
    private var currentTab = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!LicenseStore.isActivated(this)) {
            startActivity(Intent(this, LicenseActivity::class.java))
            finish()
            return
        }
        if (!Settings(this).onboarded) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }
        ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ui.root.padForSystemBars()
        ViewCompat.setOnApplyWindowInsetsListener(ui.nav) { _, insets -> insets }
        ui.nav.setOnItemSelectedListener { item ->
            currentTab = item.itemId
            show(when (item.itemId) {
                R.id.nav_models -> ModelsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> HomeFragment()
            })
            true
        }
        if (savedInstanceState == null) {
            ui.nav.selectedItemId = intent.getIntExtra(EXTRA_TAB, R.id.nav_home)
            if (!Setup.isDone(this, Setup.Item.MICROPHONE)) requestPermissions(Setup.PERMISSIONS, 1)
        } else {
            currentTab = savedInstanceState.getInt("jarvis_tab", R.id.nav_home)
            ui.nav.selectedItemId = currentTab
        }
        ui.root.alpha = 0f
        ui.root.scaleX = .985f
        ui.root.scaleY = .985f
        ui.root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520).start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("jarvis_tab", currentTab)
        super.onSaveInstanceState(outState)
    }

    fun goTo(tabId: Int) { ui.nav.selectedItemId = tabId }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.page_enter,
                R.anim.page_exit,
                R.anim.page_pop_enter,
                R.anim.page_pop_exit,
            )
            .replace(R.id.pages, fragment)
            .commit()
    }

    companion object { const val EXTRA_TAB = "tab" }
}
