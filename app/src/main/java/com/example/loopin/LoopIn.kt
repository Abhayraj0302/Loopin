package com.example.loopin

import android.app.Application
import android.os.StrictMode
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.loopin.data.presence.PresenceManager
import com.example.loopin.domain.repository.UserRepository
import com.example.loopin.ui.components.AvatarPhotoFetcher
import com.example.loopin.ui.components.AvatarPhotoKeyer
import com.example.loopin.ui.components.Base64ImageFetcher
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LoopIn : Application(), ImageLoaderFactory {

    @Inject lateinit var presenceManager: PresenceManager
    @Inject lateinit var userRepository: UserRepository

    /** The app-wide image loader, taught how to load the two kinds of picture LoopIn stores. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(AvatarPhotoKeyer())
                add(AvatarPhotoFetcher.Factory(userRepository))
                add(Base64ImageFetcher.Factory())
            }
            .crossfade(true)
            .build()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }

        presenceManager.start()
    }
}
