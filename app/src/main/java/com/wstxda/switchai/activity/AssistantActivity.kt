package com.wstxda.switchai.activity

import android.app.KeyguardManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.lifecycle.lifecycleScope
import com.wstxda.switchai.logic.PreferenceHelper
import com.wstxda.switchai.utils.Constants
import kotlinx.coroutines.launch

abstract class AssistantActivity : BaseActivity() {

    private val preferenceHelper by lazy { PreferenceHelper(this) }
    private var finishAfterCreate = true

    protected open val launchAfterResumeWhenLocked = false
    private var pendingLockedLaunch = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val keyguard = getSystemService(KeyguardManager::class.java)
        val locked = keyguard?.isKeyguardLocked == true
        if (launchAfterResumeWhenLocked) {
            Log.i("SwitchAIKeyguard", "${javaClass.simpleName}: created, keyguardLocked=$locked")
        }
        if (launchAfterResumeWhenLocked && locked) {
            pendingLockedLaunch = true
        } else {
            dispatchAssistant()
        }
    }

    override fun onPostResume() {
        super.onPostResume()
        if (pendingLockedLaunch) {
            pendingLockedLaunch = false
            Log.i("SwitchAIKeyguard", "${javaClass.simpleName}: resumed, dispatching")
            dispatchAssistant()
        }
    }

    private fun dispatchAssistant() {
        onCreateInternal()
        if (finishAfterCreate) finish()
    }

    abstract fun onCreateInternal()

    fun openAndFinish(block: suspend () -> Unit) {
        finishAfterCreate = false
        lifecycleScope.launch {
            try {
                block()
            } finally {
                finish()
            }
        }
    }

    fun createAssistantIntent(
        packageName: String, voiceInputActivity: String, defaultActivity: String
    ): Intent {
        val useVoiceInput = preferenceHelper.getBoolean(Constants.VOICE_INPUT_PREF_KEY, true)
        val className = if (useVoiceInput) voiceInputActivity else defaultActivity

        return Intent().apply {
            component = ComponentName(packageName, className)
        }
    }
}