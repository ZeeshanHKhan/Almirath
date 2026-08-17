package com.zhk.faraid.data.di

import android.content.Context
import androidx.room.Room
import com.zhk.faraid.core.repository.PreferencesRepository
import com.zhk.faraid.core.repository.SavedCaseRepository
import com.zhk.faraid.data.local.FaraidDatabase
import com.zhk.faraid.data.local.RoomSavedCaseRepository
import com.zhk.faraid.data.local.SavedCaseDao
import com.zhk.faraid.data.preferences.DataStorePreferencesRepository
import com.zhk.faraid.engine.DefaultInheritanceCalculator
import com.zhk.faraid.engine.InheritanceCalculator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FaraidDatabase =
        Room.databaseBuilder(context, FaraidDatabase::class.java, FaraidDatabase.NAME)
            // No destructive fallback. A schema change without a migration should fail the build's
            // migration test, not silently delete the user's saved calculations on update.
            .build()

    @Provides
    fun provideSavedCaseDao(database: FaraidDatabase): SavedCaseDao = database.savedCaseDao()

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    /**
     * The engine is a stateless, pure object, so a single instance is shared. It does no I/O, which
     * is why calculation runs on the caller's dispatcher rather than being pushed to a background
     * thread: a full calculation is a few microseconds of BigInteger arithmetic.
     */
    @Provides
    @Singleton
    fun provideCalculator(): InheritanceCalculator = DefaultInheritanceCalculator()

    @Provides
    @Singleton
    fun providePreferencesRepository(@ApplicationContext context: Context): PreferencesRepository =
        DataStorePreferencesRepository(context)

    @Provides
    @Singleton
    fun provideSavedCaseRepository(
        dao: SavedCaseDao,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): SavedCaseRepository = RoomSavedCaseRepository(dao, dispatcher)
}
