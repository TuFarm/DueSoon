package com.duesoon.di

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.duesoon.BuildConfig
import com.duesoon.auth.AuthRepository
import com.duesoon.auth.AuthRepositoryImpl
import com.duesoon.data.remote.ApiService
import com.duesoon.data.remote.AuthInterceptor
import com.duesoon.data.remote.FakeApiService
import com.duesoon.data.remote.TokenStore
import com.duesoon.data.remote.apiJson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/** Cấu hình kết nối và phiên đăng nhập dùng chung cho app và worker. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideTokenStore(@ApplicationContext context: Context): TokenStore =
        TokenStore(PreferenceDataStoreFactory.create {
            File(context.noBackupFilesDir, "session.preferences_pb")
        })

    @Provides
    @Singleton
    fun provideClient(auth: AuthInterceptor): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(auth)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    redactHeader("Authorization")
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService =
        if (BuildConfig.DEBUG && BuildConfig.USE_FAKE_API) FakeApiService()
        else retrofit.create(ApiService::class.java)

    @Provides
    fun provideAuthRepository(impl: AuthRepositoryImpl): AuthRepository = impl
}
