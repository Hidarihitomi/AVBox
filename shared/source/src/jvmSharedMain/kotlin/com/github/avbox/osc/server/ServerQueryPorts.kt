package com.github.avbox.osc.server

interface ServerQueryPort {

    fun dashData(): String?

    fun danmuEpisodeIndex(label: String): String

    fun proxyLocal(params: MutableMap<String, String>): Array<Any?>?
}

object ServerQueryPorts {

    @Volatile
    var ports: ServerQueryPort? = null
}
