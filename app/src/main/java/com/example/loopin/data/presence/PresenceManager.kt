package com.example.loopin.data.presence

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.loopin.core.common.ApplicationScope
import com.example.loopin.domain.model.PRESENCE_HEARTBEAT_MILLIS
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.UserRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the signed-in user's online status up to date.
 *
 * While the app is in the foreground it writes a heartbeat every [PRESENCE_HEARTBEAT_MILLIS];
 * readers treat a stale heartbeat as offline, so a killed app or a lost connection does not
 * leave the user showing as online. It follows the auth state, so presence starts right
 * after login and stops on logout.
 */
@Singleton
class PresenceManager @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    @ApplicationScope private val appScope: CoroutineScope
) {
    private val isForeground = MutableStateFlow<Boolean?>(null)

    fun start() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                isForeground.value = true
            }

            override fun onStop(owner: LifecycleOwner) {
                isForeground.value = false
            }
        })

        appScope.launch {
            combine(
                authRepository.observeAuthState().map { it?.uid }.distinctUntilChanged(),
                isForeground.filterNotNull()
            ) { uid, foreground -> uid to foreground }
                .collectLatest { (uid, foreground) ->
                    if (uid == null) return@collectLatest
                    if (foreground) {
                        while (true) {
                            userRepository.setOnlineStatus(uid, true)
                            delay(PRESENCE_HEARTBEAT_MILLIS)
                        }
                    } else {
                        userRepository.setOnlineStatus(uid, false)
                    }
                }
        }
    }
}
