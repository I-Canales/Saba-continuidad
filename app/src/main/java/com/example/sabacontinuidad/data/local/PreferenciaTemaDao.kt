package com.example.sabacontinuidad.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "preferencia_tema")
data class PreferenciaTemaEntity(
    @PrimaryKey val id: Int = 1,
    val modo: String
)

@Dao
interface PreferenciaTemaDao {
    @Query("SELECT modo FROM preferencia_tema WHERE id = 1")
    fun observarModo(): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun inicializar(preferencia: PreferenciaTemaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(preferencia: PreferenciaTemaEntity)
}