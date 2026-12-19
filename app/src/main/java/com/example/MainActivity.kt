package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BukuGuruRepository
import com.example.data.PreferencesStore
import com.example.ui.BukuGuruApp
import com.example.ui.auth.AuthScreen
import com.example.ui.theme.BukuGuruTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.BukuGuruViewModel
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val preferencesStore = PreferencesStore(applicationContext)

        setContent {
            val themePreference by preferencesStore.themePreference
                .collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
            val scope = rememberCoroutineScope()

            BukuGuruTheme(themePreference = themePreference) {
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
                } else {
                    val uid = user.uid
                    key(uid) {
                        val vm: BukuGuruViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing"
                                    }
                                    val dbId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(dbId)
                                    BukuGuruViewModel(
                                        repository = BukuGuruRepository(db),
                                        currentUserId = uid,
                                        userDisplayName = user.displayName ?: "Guru",
                                        userEmail = user.email.orEmpty(),
                                        userPhotoUrl = user.photoUrl?.toString(),
                                    )
                                }
                            }
                        )
                        BukuGuruApp(
                            viewModel = vm,
                            themePreference = themePreference,
                            onThemeChange = { pref ->
                                scope.launch { preferencesStore.setThemePreference(pref) }
                            },
                            onSignedOut = { currentUser = null },
                        )
                    }
                }
            }
        }
    }
}
