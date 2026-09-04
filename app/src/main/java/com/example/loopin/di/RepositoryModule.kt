package com.example.loopin.di

import com.example.loopin.data.repository.AuthRepositoryImpl
import com.example.loopin.data.repository.ChatRepositoryImpl
import com.example.loopin.data.repository.UserRepositoryImpl
import com.example.loopin.domain.repository.AuthRepository
import com.example.loopin.domain.repository.ChatRepository
import com.example.loopin.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        authRepositoryImpl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(
        chatRepositoryImpl: ChatRepositoryImpl
    ): ChatRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        userRepositoryImpl: UserRepositoryImpl
    ): UserRepository
}
