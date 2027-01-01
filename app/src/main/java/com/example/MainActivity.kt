package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.AgriProApp

private const val CRASH_PREFS = "agropro_crash_prefs"
private const val KEY_LAST_CRASH = "last_crash_trace"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        installCrashRecorder(applicationContext)

        // Configure Firebase App Check with launch intent before Compose UI or ViewModels
        configureAppCheck(this, intent)

        val prefs = getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
        val initialCrashLog = prefs.getString(KEY_LAST_CRASH, null)

        enableEdgeToEdge()
        setContent {
            var crashLogToShow by remember { mutableStateOf(initialCrashLog) }

            AgriProApp()

            val currentLog = crashLogToShow
            if (!currentLog.isNullOrBlank()) {
                AlertDialog(
                    onDismissRequest = {
                        prefs.edit().remove(KEY_LAST_CRASH).apply()
                        crashLogToShow = null
                    },
                    title = { Text("سجل آخر خطأ") },
                    text = {
                        Text(
                            text = currentLog,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        )
                    },
                    confirmButton = {
                        Button(onClick = {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("AgroPro Crash Log", currentLog))
                            Toast.makeText(this@MainActivity, "تم نسخ سجل الخطأ", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("نسخ السجل")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            prefs.edit().remove(KEY_LAST_CRASH).apply()
                            crashLogToShow = null
                        }) {
                            Text("إغلاق")
                        }
                    }
                )
            }
        }
    }

    private fun installCrashRecorder(appContext: Context) {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = throwable.stackTraceToString().take(4000)
                appContext.getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, trace)
                    .commit()
            } catch (_: Exception) {
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }
}
