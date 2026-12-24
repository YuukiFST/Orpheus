package com.yuukifst.orpheus.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DeezerRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FastOkHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BackupGson

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class AppScope
