package com.duesoon.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Cung cấp OkHttpClient, Retrofit và ApiService.
 *
 * TODO(Toàn – tuần 2):
 * - OkHttpClient: timeout 15s, AuthInterceptor, HttpLoggingInterceptor chỉ ở debug
 *   (dùng `BuildConfig.DEBUG`).
 * - Retrofit: baseUrl = `BuildConfig.BASE_URL`, converter kotlinx.serialization
 *   (`Json { ignoreUnknownKeys = true }`).
 * - `@Provides @Singleton fun provideApiService(retrofit: Retrofit): ApiService`.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule
