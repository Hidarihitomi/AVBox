package com.github.avbox.osc.ui.platform

import android.content.Context
import com.github.avbox.osc.platform.toast.AndroidToast

actual object PlatformToast {
    fun install(context: Context) = AndroidToast.install(context)

    actual fun show(message: CharSequence) = AndroidToast.show(message)

    actual fun show(message: CharSequence, long: Boolean) = AndroidToast.show(message, long)
}
