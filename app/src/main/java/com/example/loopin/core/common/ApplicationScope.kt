package com.example.loopin.core.common

import javax.inject.Qualifier

/** A coroutine scope that lives as long as the app process, for work that must outlive a screen. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
