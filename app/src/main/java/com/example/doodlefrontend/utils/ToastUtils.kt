package com.example.doodlefrontend.utils

import android.content.Context
import android.widget.Toast

object ToastUtils {
    private var currentToast: Toast? = null

    /**
     * Cancels any active status toast before showing the next one so transitions like
     * "Sending..." -> "Done!" or an error update immediately without queueing delays.
     */
    fun show(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
        currentToast?.cancel()
        currentToast = Toast.makeText(context.applicationContext, message, duration).also {
            it.show()
        }
    }
}
