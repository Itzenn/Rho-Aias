package com.rhoaias.studio.data.local

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rhoaias.studio.domain.model.AppConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface AppConfigDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(config: AppConfig): Long

    @Update
    suspend fun update(config: AppConfig): Int

    @Query("DELETE FROM app_configs WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("SELECT * FROM app_configs ORDER BY updatedAt DESC")
    fun getAll(): Flow<List<AppConfig>>

    @Query("SELECT * FROM app_configs WHERE id = :id")
    fun getById(id: Long): LiveData<AppConfig?>

    @Query("SELECT * FROM app_configs WHERE packageName = :packageName")
    fun getByPackageName(packageName: String): LiveData<AppConfig?>
}