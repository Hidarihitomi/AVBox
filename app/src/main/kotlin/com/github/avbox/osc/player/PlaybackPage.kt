package com.github.avbox.osc.player

import android.view.ViewGroup

interface PlaybackPage {

    fun renderSlot(): ViewGroup

    fun viewBridge(): PlaybackViewBridge

    fun onServiceStopped()

    

    fun isAudioOnlyPage(): Boolean = false
}
