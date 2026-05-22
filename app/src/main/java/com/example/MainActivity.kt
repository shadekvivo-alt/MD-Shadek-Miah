package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.EmotionalTTSManager
import com.example.ui.studio.AnimationStudioScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AnimationStudioViewModel

class MainActivity : ComponentActivity() {

    private lateinit var ttsManager: EmotionalTTSManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize the premium vocal speech synthesis engine
        ttsManager = EmotionalTTSManager(this) { success ->
            // System TTS Engine initialized successfully
        }

        setContent {
            MyApplicationTheme {
                val studioViewModel: AnimationStudioViewModel = viewModel()
                
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AnimationStudioScreen(
                        viewModel = studioViewModel,
                        ttsManager = ttsManager,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up text-to-speech hardware resources to prevent memory leaks
        ttsManager.shutdown()
    }
}

