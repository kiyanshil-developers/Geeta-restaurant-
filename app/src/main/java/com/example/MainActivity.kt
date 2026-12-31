package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.RestaurantBranch
import com.example.data.UserRole
import com.example.ui.GeetaRestaurantApp
import com.example.ui.PortalLoginScreen
import com.example.ui.theme.GeetaRestaurantTheme
import com.example.util.QrCodeUtils
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

data class PendingPortalUnlock(
    val role: UserRole,
    val displayName: String,
    val branch: RestaurantBranch?,
    val customerEmail: String?,
    val customerPhone: String?,
    val tableNumber: Int
)

class MainActivity : ComponentActivity() {

    private var deepLinkTableState = mutableStateOf<Int?>(null)
    private var deepLinkBranchState = mutableStateOf<RestaurantBranch?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        deepLinkTableState.value = extractTableFromIntent(intent)
        deepLinkBranchState.value = extractBranchFromIntent(intent)

        setContent {
            GeetaRestaurantTheme {
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
                var pendingUnlock by remember { mutableStateOf<PendingPortalUnlock?>(null) }
                val deepLinkTable by deepLinkTableState
                val deepLinkBranch by deepLinkBranchState

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose {
                        Firebase.auth.removeAuthStateListener(listener)
                    }
                }

                val user = currentUser
                if (user == null) {
                    // Open the unified Portal Login Screen directly on launch (no extra splash login page)
                    PortalLoginScreen(
                        tables = emptyList(),
                        defaultBranch = deepLinkBranch ?: RestaurantBranch.VESU,
                        defaultTableNumber = deepLinkTable ?: 1,
                        googleDisplayName = null,
                        googleAccountEmail = null,
                        isGoogleSignedIn = false,
                        onPortalUnlocked = { role, displayName, branch, email, phone, tableNum ->
                            pendingUnlock = PendingPortalUnlock(
                                role = role,
                                displayName = displayName,
                                branch = branch,
                                customerEmail = email,
                                customerPhone = phone,
                                tableNumber = tableNum
                            )
                            currentUser = Firebase.auth.currentUser
                        },
                        onSignOutGoogle = {}
                    )
                } else {
                    val displayName = user.displayName?.takeIf { it.isNotBlank() }
                        ?: user.email?.substringBefore("@")
                        ?: "Guest"
                    key(user.uid) {
                        GeetaRestaurantApp(
                            currentUserId = user.uid,
                            userDisplayName = displayName,
                            googleAccountEmail = user.email,
                            initialBranchFromDeepLink = deepLinkBranch,
                            initialTableFromDeepLink = deepLinkTable,
                            initialPortalUnlock = pendingUnlock,
                            onConsumeInitialPortalUnlock = { pendingUnlock = null },
                            onSignedOut = {
                                pendingUnlock = null
                                currentUser = null
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTableFromIntent(intent)?.let { tableNum ->
            deepLinkTableState.value = tableNum
        }
        extractBranchFromIntent(intent)?.let { branch ->
            deepLinkBranchState.value = branch
        }
    }

    private fun extractTableFromIntent(intent: Intent?): Int? {
        val data = intent?.data ?: return null
        return QrCodeUtils.parseTableNumber(data.toString())
    }

    private fun extractBranchFromIntent(intent: Intent?): RestaurantBranch? {
        val data = intent?.data ?: return null
        return QrCodeUtils.parseBranch(data.toString())
    }
}
