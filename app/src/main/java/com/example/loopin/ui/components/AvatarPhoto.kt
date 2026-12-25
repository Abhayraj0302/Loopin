package com.example.loopin.ui.components

import android.util.Base64
import coil.ImageLoader
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.key.Keyer
import coil.request.Options
import com.example.loopin.domain.repository.UserRepository
import okio.Buffer
import java.io.IOException

/** Identifies one version of one person's profile photo; Coil loads and caches it by this. */
data class AvatarPhoto(val uid: String, val version: Long)

class AvatarPhotoKeyer : Keyer<AvatarPhoto> {
    override fun key(data: AvatarPhoto, options: Options): String = "avatar_${data.uid}_${data.version}"
}

class AvatarPhotoFetcher(
    private val data: AvatarPhoto,
    private val options: Options,
    private val userRepository: UserRepository
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val base64 = userRepository.getProfilePhoto(data.uid, data.version)
            ?: throw IOException("Profile photo unavailable")
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        return SourceResult(
            source = ImageSource(Buffer().write(bytes), options.context),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val userRepository: UserRepository) : Fetcher.Factory<AvatarPhoto> {
        override fun create(data: AvatarPhoto, options: Options, imageLoader: ImageLoader): Fetcher =
            AvatarPhotoFetcher(data, options, userRepository)
    }
}
