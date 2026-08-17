package com.zhk.faraid.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedCaseDao {

    @Query(
        """
        SELECT c.id, c.label, c.saved_at AS savedAt, c.madhhab, c.estate_minor_units AS estateMinorUnits,
               c.currency_code AS currencyCode,
               (SELECT COALESCE(SUM(h.count), 0) FROM saved_heir h WHERE h.case_id = c.id) AS heirCount
        FROM saved_case c
        ORDER BY c.saved_at DESC
        """,
    )
    fun observeSummaries(): Flow<List<SavedCaseSummaryRow>>

    @Query("SELECT * FROM saved_case WHERE id = :id")
    suspend fun findCase(id: Long): SavedCaseEntity?

    @Query("SELECT * FROM saved_heir WHERE case_id = :id")
    suspend fun findHeirs(id: Long): List<SavedHeirEntity>

    @Query("SELECT * FROM saved_allocation WHERE case_id = :id")
    suspend fun findAllocations(id: Long): List<SavedAllocationEntity>

    @Query("SELECT * FROM saved_blocked WHERE case_id = :id")
    suspend fun findBlocked(id: Long): List<SavedBlockedEntity>

    @Query("SELECT * FROM saved_trace WHERE case_id = :id ORDER BY step_index ASC")
    suspend fun findTrace(id: Long): List<SavedTraceEntity>

    @Insert suspend fun insertCase(entity: SavedCaseEntity): Long
    @Insert suspend fun insertHeirs(entities: List<SavedHeirEntity>)
    @Insert suspend fun insertAllocations(entities: List<SavedAllocationEntity>)
    @Insert suspend fun insertBlocked(entities: List<SavedBlockedEntity>)
    @Insert suspend fun insertTrace(entities: List<SavedTraceEntity>)

    /**
     * One transaction for the whole case. A half-saved calculation — heirs recorded but allocations
     * missing — would reopen as a distribution that does not add up, so it must be all or nothing.
     */
    @Transaction
    suspend fun insertComplete(
        entity: SavedCaseEntity,
        heirs: List<SavedHeirEntity>,
        allocations: List<SavedAllocationEntity>,
        blocked: List<SavedBlockedEntity>,
        trace: List<SavedTraceEntity>,
    ): Long {
        val id = insertCase(entity)
        insertHeirs(heirs.map { it.copy(caseId = id) })
        insertAllocations(allocations.map { it.copy(caseId = id) })
        insertBlocked(blocked.map { it.copy(caseId = id) })
        insertTrace(trace.map { it.copy(caseId = id) })
        return id
    }

    @Query("DELETE FROM saved_case WHERE id = :id")
    suspend fun deleteCase(id: Long)

    /** Cascades to every child table. The privacy control in settings depends on that. */
    @Query("DELETE FROM saved_case")
    suspend fun deleteAllCases()

    @Query("SELECT COUNT(*) FROM saved_case")
    suspend fun countCases(): Int
}

data class SavedCaseSummaryRow(
    val id: Long,
    val label: String,
    val savedAt: Long,
    val madhhab: String,
    val estateMinorUnits: Long,
    val currencyCode: String,
    val heirCount: Int,
)

@Database(
    entities = [
        SavedCaseEntity::class,
        SavedHeirEntity::class,
        SavedAllocationEntity::class,
        SavedBlockedEntity::class,
        SavedTraceEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FaraidDatabase : RoomDatabase() {
    abstract fun savedCaseDao(): SavedCaseDao

    companion object {
        const val NAME = "faraid.db"

        /**
         * Deliberately no `fallbackToDestructiveMigration()`. Losing a family's saved calculations
         * on an app update is not an acceptable failure mode, so every schema change must ship a
         * real migration and a migration test.
         */
        const val MIGRATION_POLICY = "explicit-migrations-only"
    }
}
