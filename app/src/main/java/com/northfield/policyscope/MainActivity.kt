package com.northfield.policyscope

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.policyscope.ui.screens.PolicyScopeRootScreen
import com.northfield.policyscope.ui.theme.PolicyScopeTheme
import com.northfield.policyscope.ui.viewmodel.PolicyScopeViewModel
import com.northfield.policyscope.ui.viewmodel.WorkspaceTab

class MainActivity : ComponentActivity() {

    private val viewModel: PolicyScopeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val initialTab =
            when (intent?.action) {
                "com.northfield.policyscope.ACTION_SIMULATE" -> WorkspaceTab.SIMULATOR
                else -> WorkspaceTab.MATRIX
            }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            PolicyScopeTheme(dynamicColor = state.dynamicColorEnabled) {
                PolicyScopeRootScreen(
                    viewModel = viewModel,
                    initialTab = initialTab,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        if (incoming == null) return
        val sharedUri: Uri? =
            when (incoming.action) {
                Intent.ACTION_SEND -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        incoming.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        incoming.getParcelableExtra(Intent.EXTRA_STREAM)
                    }
                }
                Intent.ACTION_VIEW -> incoming.data
                else -> null
            }
        if (sharedUri != null) {
            viewModel.handleIncomingShareUri(sharedUri)
        }
    }
}
