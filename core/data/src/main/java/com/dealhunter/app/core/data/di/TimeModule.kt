package com.dealhunter.app.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/**
 * Fornece o [Clock] do app, no fuso do aparelho (o horário dos alertas é local). Classes que
 * precisam da hora recebem o relógio por construtor e os testes usam `Clock.fixed`, em vez de
 * depender de `System.currentTimeMillis()`.
 */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
