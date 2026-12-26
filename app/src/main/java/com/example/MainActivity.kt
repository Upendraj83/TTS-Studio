package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.StudioDatabase
import com.example.data.StudioRepository
import com.example.engine.AndroidTtsEngine
import com.example.firebase.CloudStudioRepository
import com.example.firebase.GeminiAiService
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutGoogle
import com.example.ui.StudioViewModel
import com.example.ui.StudioViewModelFactory
import com.example.ui.TtsStudioApp
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.io.File

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run before Compose UI, ViewModels, or Firebase API calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            MyApplicationTheme {
                val context = LocalContext.current
                val appContext = context.applicationContext
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                var currentUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }

                DisposableEffect(Unit) {
                    val auth = Firebase.auth
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUid = firebaseAuth.currentUser?.uid
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                val uid = currentUid
                if (uid == null) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUid = Firebase.auth.currentUser?.uid
                        },
                    )
                } else {
                    key(uid) {
                        val factory = remember(uid) {
                            val database = StudioDatabase.getInstance(appContext)
                            val repository = StudioRepository(database)
                            val ttsEngine = AndroidTtsEngine(appContext)
                            val cloudRepo = CloudStudioRepository(appContext)
                            val exportsDir = File(appContext.filesDir, "exports").apply { mkdirs() }
                            val aiService = GeminiAiService(exportsDir)
                            StudioViewModelFactory(
                                appContext = appContext,
                                ttsEngine = ttsEngine,
                                repository = repository,
                                cloudRepo = cloudRepo,
                                aiService = aiService,
                            )
                        }
                        val studioViewModel: StudioViewModel = viewModel(
                            key = uid,
                            factory = factory,
                        )
                        TtsStudioApp(
                            viewModel = studioViewModel,
                            onSignOut = {
                                signOutGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUid = null },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
