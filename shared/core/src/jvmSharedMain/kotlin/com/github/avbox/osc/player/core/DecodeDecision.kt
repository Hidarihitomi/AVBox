package com.github.avbox.osc.player.core

import org.json.JSONObject

object DecodeDecision {

    @JvmStatic
    fun isExoDecodeApplied(playerCfg: JSONObject?): Boolean {
        val exoDecode = if (playerCfg == null) null else playerCfg.optString("exo", "硬解码") // i18n: keep
        return isExoDecodeApplied(exoDecode, CodecPreferences.preferSoftwareDecode)
    }

    @JvmStatic
    fun isExoDecodeApplied(exoDecode: String?, preferSoftwareDecode: Boolean): Boolean {
        return ("软解码" == exoDecode) == preferSoftwareDecode // i18n: keep
    }

    

    @JvmStatic
    fun decodeDisplayIndex(actualKind: PlayerDecodeKind, configuredExo: String?): Int = when (actualKind) {
        PlayerDecodeKind.SOFTWARE -> 1
        PlayerDecodeKind.HARDWARE -> 0
        PlayerDecodeKind.UNKNOWN -> if ("软解码" == configuredExo) 1 else 0 // i18n: keep
    }

    @JvmStatic
    fun pendingDecodeIndex(
        pending: String?,
        pendingAt: Long,
        pendingGeneration: Int,
        now: Long,
        currentGeneration: Int,
        timeoutMs: Long,
    ): Int? {
        if (pending == null) return null
        if (now - pendingAt > timeoutMs) return null
        if (pendingGeneration != currentGeneration) return null
        return if ("软解码" == pending) 1 else 0 // i18n: keep
    }

    

    @JvmStatic
    fun shouldSkipSoftDecodeFallback(
        softCandidateName: String?,
        currentCodecName: String?,
        currentKind: PlayerDecodeKind,
    ): Boolean {
        if (currentKind != PlayerDecodeKind.SOFTWARE) return false
        if (currentCodecName.isNullOrEmpty()) return false
        if (!softCandidateName.isNullOrEmpty()) return softCandidateName == currentCodecName
        return true
    }

    @JvmStatic
    fun shouldSkipHardDecodeFallback(
        hardCandidateName: String?,
        currentCodecName: String?,
        currentKind: PlayerDecodeKind,
    ): Boolean {
        if (currentKind == PlayerDecodeKind.HARDWARE) return true
        if (currentCodecName.isNullOrEmpty()) return false
        if (hardCandidateName.isNullOrEmpty()) return false
        return hardCandidateName == currentCodecName
    }
}
