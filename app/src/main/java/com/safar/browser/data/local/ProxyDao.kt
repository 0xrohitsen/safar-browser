package com.safar.browser.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.safar.browser.data.model.ProxyProfile
import kotlinx.coroutines.flow.Flow

@Dao
interface ProxyDao {
    @Query("SELECT * FROM proxy_profiles ORDER BY isDefault DESC, createdAt DESC")
    fun getAllProxies(): Flow<List<ProxyProfile>>

    @Query("SELECT COUNT(*) FROM proxy_profiles")
    suspend fun getCount(): Int

    @Query("SELECT * FROM proxy_profiles WHERE id = :id LIMIT 1")
    suspend fun getProxyById(id: Long): ProxyProfile?

    @Query("SELECT * FROM proxy_profiles WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultProxy(): ProxyProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProxy(proxy: ProxyProfile): Long

    @Update
    suspend fun updateProxy(proxy: ProxyProfile)

    @Delete
    suspend fun deleteProxy(proxy: ProxyProfile)

    @Query("DELETE FROM proxy_profiles WHERE id = :id")
    suspend fun deleteProxyById(id: Long)

    @Query("UPDATE proxy_profiles SET isDefault = 0")
    suspend fun clearAllDefaults()

    @Query("UPDATE proxy_profiles SET isDefault = 1 WHERE id = :id")
    suspend fun setDefaultProxy(id: Long)
}
