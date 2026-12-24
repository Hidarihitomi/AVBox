package com.github.avbox.osc.bean

interface TmdbPosterCache {
    fun cachedVideoPoster(video: Movie.Video): String? = tmdbCachedPoster(video.name, video.year, video.en)


    fun tmdbCachedPoster(name: String?, year: Int, altName: String?): String?
}
