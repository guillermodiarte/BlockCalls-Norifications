package com.guillehack.callblocker.di

import android.content.Context
import androidx.room.Room
import com.guillehack.callblocker.data.local.AppDatabase
import com.guillehack.callblocker.data.local.BlockedLogDao
import com.guillehack.callblocker.data.local.BlockedNumberDao
import com.guillehack.callblocker.data.repository.BlockerRepositoryImpl
import com.guillehack.callblocker.domain.repository.BlockerRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindBlockerRepository(
        impl: BlockerRepositoryImpl
    ): BlockerRepository
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "call_blocker_db"
        )
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .build()
    }

    @Provides
    fun provideBlockedNumberDao(database: AppDatabase): BlockedNumberDao =
        database.blockedNumberDao()

    @Provides
    fun provideBlockedLogDao(database: AppDatabase): BlockedLogDao =
        database.blockedLogDao()
}
