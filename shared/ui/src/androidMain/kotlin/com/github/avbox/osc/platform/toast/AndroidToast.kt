package com.github.avbox.osc.platform.toast

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast

object AndroidToast {

    private var appContext: Context? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var presenter: ((String, Boolean) -> (() -> Unit))? = null

    fun bind(host: (String, Boolean) -> (() -> Unit)): () -> Unit {
        presenter = host
        return { if (presenter === host) presenter = null }
    }

    fun install(context: Context) {
        appContext = context.applicationContext ?: context
    }

    fun show(message: CharSequence, long: Boolean = false) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showCancellable(message, long)
        } else {
            mainHandler.post { showCancellable(message, long) }
        }
    }

    fun showCancellable(message: CharSequence, long: Boolean = false): () -> Unit {
        presenter?.let { return it(message.toString(), long) }
        val context = appContext ?: return {}
        val toast = Toast.makeText(context, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT)
        toast.show()
        return toast::cancel
    }
}
