package com.yondalog

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.yondalog.data.sync.DriveSyncManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var syncManager: DriveSyncManager
    private val sharedTextState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            YondaLogApp(sharedTextState.value)
        }

        sharedTextState.value = extractSharedText(intent)
        syncManager.enqueueStartup()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        sharedTextState.value = extractSharedText(intent)
    }

    private fun extractSharedText(intent: Intent): String? {
        return if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
    }
}
