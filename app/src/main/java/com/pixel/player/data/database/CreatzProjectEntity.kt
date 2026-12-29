package com.pixel.player.data.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "creatz_projects", indices = [Index("updatedAt")])
data class CreatzProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String,
    val genre: String = "",
    val moodStory: String = "",
    val description: String = "",
    val artworkUri: String? = null,
    val stage: String = "Idea",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "creatz_tracks",
    foreignKeys = [ForeignKey(
        entity = CreatzProjectEntity::class,
        parentColumns = ["id"],
        childColumns = ["projectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("projectId")]
)
data class CreatzTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val stage: String = "Idea",
    val sortOrder: Int = 0,
    val key: String? = null,
    val bpm: Int? = null,
    val lyrics: String = ""
)

@Entity(
    tableName = "creatz_demos",
    foreignKeys = [ForeignKey(
        entity = CreatzTrackEntity::class,
        parentColumns = ["id"],
        childColumns = ["trackId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("trackId")]
)
data class CreatzDemoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val title: String,
    val audioUri: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface CreatzProjectDao {
    @Query("SELECT * FROM creatz_projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<CreatzProjectEntity>>

    @Query("SELECT * FROM creatz_projects WHERE id = :id")
    fun observeProject(id: Long): Flow<CreatzProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProject(project: CreatzProjectEntity): Long

    @Query("DELETE FROM creatz_projects WHERE id = :id")
    suspend fun deleteProject(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTrack(track: CreatzTrackEntity): Long

    @Query("SELECT * FROM creatz_tracks WHERE projectId = :projectId ORDER BY sortOrder, id")
    fun observeTracks(projectId: Long): Flow<List<CreatzTrackEntity>>

    @Query("UPDATE creatz_tracks SET stage = :stage WHERE id = :trackId")
    suspend fun updateTrackStage(trackId: Long, stage: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDemo(demo: CreatzDemoEntity): Long

    @Query("SELECT * FROM creatz_demos WHERE trackId = :trackId ORDER BY createdAt DESC")
    fun observeDemos(trackId: Long): Flow<List<CreatzDemoEntity>>
}
