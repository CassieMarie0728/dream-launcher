package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.core.ai.configureAppCheck
import com.example.ui.MainScreen
import com.example.ui.MainViewModel

class MainActivity : ComponentActivity() {

    companion object {
        const val REQUEST_CODE_CONFIGURE_WIDGET = 1091
    }

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            MainScreen(viewModel = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        (application as? LauncherApp)?.container?.widgetHostManager?.startListening()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNotificationListenerStatus()
    }

    override fun onStop() {
        super.onStop()
        (application as? LauncherApp)?.container?.widgetHostManager?.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeButtonPressed()
        }
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CONFIGURE_WIDGET) {
            viewModel.onWidgetConfigureResult(resultCode == RESULT_OK)
        }
    }
}
