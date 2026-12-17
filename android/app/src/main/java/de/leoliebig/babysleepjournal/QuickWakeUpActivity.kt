package de.leoliebig.babysleepjournal

import android.app.Activity
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Logs a wake-up and closes right away. Opened by back-tap gestures. */
class QuickWakeUpActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appContext = applicationContext
        // Outlives the activity, which finishes immediately.
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            appContext.perform(TrackingAction.WOKE_UP)
        }
        finish()
    }
}
