package com.github.avbox.osc.bean

enum class HomeKind { Animation, LiveAction, Unknown }

data class HomePosterRequest(val video: Movie.Video, val kind: HomeKind)

interface TmdbPosterCache {
    fun cachedVideoPoster(video: Movie.Video): String? = tmdbCachedPoster(video.name, video.year, video.en)


    fun tmdbCachedPoster(name: String?, year: Int, altName: String?): String?
}
