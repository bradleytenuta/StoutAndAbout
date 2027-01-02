package com.bradleytenuta.stoutandabout.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PubVisitDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVisit(visit: PubVisitEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertVisits(visits: List<PubVisitEntity>)

    @Query(
        """
        SELECT
            pubId,
            pubName,
            brand,
            postcode,
            COUNT(*) AS visitCount,
            MIN(enteredAtEpochMs) AS firstVisitedAtEpochMs,
            MAX(enteredAtEpochMs) AS lastVisitedAtEpochMs,
            MIN(localDate) AS firstVisitedLocalDate,
            MAX(localDate) AS lastVisitedLocalDate
        FROM pub_visits
        GROUP BY pubId
        ORDER BY lastVisitedAtEpochMs DESC, pubName ASC
        """
    )
    fun observeVisitedPubs(): Flow<List<VisitedPubSummary>>

    @Query(
        """
        SELECT
            pubId,
            pubName,
            brand,
            postcode,
            COUNT(*) AS visitCount,
            MIN(enteredAtEpochMs) AS firstVisitedAtEpochMs,
            MAX(enteredAtEpochMs) AS lastVisitedAtEpochMs,
            MIN(localDate) AS firstVisitedLocalDate,
            MAX(localDate) AS lastVisitedLocalDate
        FROM pub_visits
        WHERE :escapedQuery = ''
           OR LOWER(pubName) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
           OR LOWER(COALESCE(brand, '')) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
           OR LOWER(COALESCE(postcode, '')) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
        GROUP BY pubId
        ORDER BY lastVisitedAtEpochMs DESC, pubName ASC
        """
    )
    fun searchVisitedPubs(escapedQuery: String): Flow<List<VisitedPubSummary>>

    @Query("SELECT COUNT(DISTINCT pubId) FROM pub_visits")
    fun observeUniqueVisitedPubCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pub_visits")
    fun observeTotalVisitCount(): Flow<Int>

    @Query("SELECT * FROM pub_visits ORDER BY enteredAtEpochMs DESC")
    fun observeAllVisits(): Flow<List<PubVisitEntity>>

    @Query(
        """
        SELECT * FROM pub_visits
        WHERE :escapedQuery = ''
           OR LOWER(pubName) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
           OR LOWER(COALESCE(brand, '')) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
           OR LOWER(COALESCE(postcode, '')) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'
        ORDER BY enteredAtEpochMs DESC
        """
    )
    fun searchAllVisits(escapedQuery: String): Flow<List<PubVisitEntity>>

    @Query("SELECT * FROM pub_visits WHERE pubId = :pubId ORDER BY enteredAtEpochMs DESC")
    fun observeVisitsForPub(pubId: String): Flow<List<PubVisitEntity>>

    @Query("SELECT * FROM pub_visits ORDER BY enteredAtEpochMs DESC")
    suspend fun getAllVisitsOnce(): List<PubVisitEntity>

    @Query("DELETE FROM pub_visits")
    suspend fun clearAllVisits()
}
