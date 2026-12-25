package com.example.loopin.ui.components

import android.util.Base64
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import okio.Buffer

/**
 * An image stored as Base64 text inside a message. Handing this to Coil (instead of decoded
 * bytes) moves the Base64 decoding off the main thread and lets the memory cache, keyed by
 * [id], skip it entirely when the picture scrolls back into view.
 */
class Base64Image(val id: String, val base64: String) {
    override fun equals(other: Any?): Boolean = other is Base64Image && other.id == id
    override fun hashCode(): Int = id.hashCode()
}

class Base64ImageFetcher(
    private val data: Base64Image,
    private val options: Options
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bytes = Base64.decode(data.base64, Base64.DEFAULT)
        return SourceResult(
            source = ImageSource(Buffer().write(bytes), options.context),
            mimeType = "image/jpeg",
            dataSource = DataSource.MEMORY
        )
    }

    class Factory : Fetcher.Factory<Base64Image> {
        override fun create(data: Base64Image, options: Options, imageLoader: ImageLoader): Fetcher =
            Base64ImageFetcher(data, options)
    }
}
