package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pathOrUri: String,
    val isSafTree: Boolean,
    val templateId: String,
    val lastOpenedAt: Long,
    val activeFilePath: String? = null,
    val customTabSize: Int? = null,
    val customUseSpaces: Boolean? = null,
)

@Entity(tableName = "open_tabs")
data class OpenTabEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val displayName: String,
    val pathOrUri: String,
    val relativePath: String,
    val isSaf: Boolean,
    val cursorOffset: Int,
    val sortOrder: Int,
)

@Entity(tableName = "extensions")
data class ExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val kind: String,
    val permissionsJson: String,
    val payloadJson: String,
    val isEnabled: Boolean,
    val isBundled: Boolean,
    val installedAt: Long,
)

@Entity(tableName = "git_credentials")
data class GitCredentialEntity(
    @PrimaryKey val id: String,
    val host: String,
    val username: String,
    val encryptedSecretBase64: String,
    val ivBase64: String,
    val createdAt: Long,
)

@Entity(tableName = "ide_settings")
data class IdeSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val fontSizeSp: Float = 13.5f,
    val tabSize: Int = 4,
    val useSpaces: Boolean = true,
    val wordWrap: Boolean = false,
    val showMinimap: Boolean = true,
    val showLineNumbers: Boolean = true,
    val autoSave: Boolean = true,
    val activePaletteId: String = "mono_void",
    val gitAuthorName: String = "MonoCodes Developer",
    val gitAuthorEmail: String = "dev@monocodes.local",
)

@Entity(tableName = "plugins")
data class PluginEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val summary: String,
    val shortcutHint: String,
    val isEnabled: Boolean,
    val sortOrder: Int,
)

@Dao
interface PluginDao {
    @Query("SELECT * FROM plugins ORDER BY sortOrder ASC")
    fun observePlugins(): Flow<List<PluginEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(plugins: List<PluginEntity>)

    @Query("UPDATE plugins SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY lastOpenedAt DESC")
    fun observeWorkspaces(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE id = :id")
    suspend fun getWorkspaceById(id: String): WorkspaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspace(entity: WorkspaceEntity)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteWorkspace(id: String)

    @Query("SELECT * FROM open_tabs WHERE workspaceId = :workspaceId ORDER BY sortOrder ASC")
    suspend fun getTabsForWorkspace(workspaceId: String): List<OpenTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTabs(tabs: List<OpenTabEntity>)

    @Query("DELETE FROM open_tabs WHERE workspaceId = :workspaceId")
    suspend fun clearTabsForWorkspace(workspaceId: String)
}

@Dao
interface ExtensionDao {
    @Query("SELECT * FROM extensions ORDER BY isBundled DESC, installedAt DESC")
    fun observeExtensions(): Flow<List<ExtensionEntity>>

    @Query("SELECT id FROM extensions")
    suspend fun getAllExtensionIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExtension(entity: ExtensionEntity)

    @Query("UPDATE extensions SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM extensions WHERE id = :id AND isBundled = 0")
    suspend fun deleteCustomExtension(id: String)

    @Query("SELECT COUNT(*) FROM extensions")
    suspend fun countExtensions(): Int
}

@Dao
interface GitCredentialDao {
    @Query("SELECT * FROM git_credentials ORDER BY createdAt DESC")
    fun observeCredentials(): Flow<List<GitCredentialEntity>>

    @Query("SELECT * FROM git_credentials WHERE host = :host LIMIT 1")
    suspend fun getCredentialForHost(host: String): GitCredentialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredential(entity: GitCredentialEntity)

    @Query("DELETE FROM git_credentials WHERE id = :id")
    suspend fun deleteCredential(id: String)
}

@Dao
interface IdeSettingsDao {
    @Query("SELECT * FROM ide_settings WHERE id = 1")
    fun observeSettings(): Flow<IdeSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: IdeSettingsEntity)
}

@Database(
    entities = [
        WorkspaceEntity::class,
        OpenTabEntity::class,
        ExtensionEntity::class,
        GitCredentialEntity::class,
        IdeSettingsEntity::class,
        PluginEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MonoDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun extensionDao(): ExtensionDao
    abstract fun gitCredentialDao(): GitCredentialDao
    abstract fun ideSettingsDao(): IdeSettingsDao
    abstract fun pluginDao(): PluginDao

    companion object {
        @Volatile
        private var instance: MonoDatabase? = null

        fun getInstance(context: Context): MonoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonoDatabase::class.java,
                    "monocodes_ide.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
