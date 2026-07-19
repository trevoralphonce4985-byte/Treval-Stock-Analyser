package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
    // Documents
    @Query("SELECT * FROM parsed_documents ORDER BY dateParsed DESC")
    fun getAllDocuments(): Flow<List<ParsedDocumentInfo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: ParsedDocumentInfo): Long

    @Query("DELETE FROM parsed_documents WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Query("DELETE FROM holdings WHERE documentId = :documentId")
    suspend fun deleteHoldingsByDocumentId(documentId: Long)

    @Query("DELETE FROM market_data WHERE documentId = :documentId")
    suspend fun deleteMarketDataByDocumentId(documentId: Long)

    @Query("DELETE FROM recommendations WHERE documentId = :documentId")
    suspend fun deleteRecommendationsByDocumentId(documentId: Long)

    // Holdings
    @Query("SELECT * FROM holdings ORDER BY marketValue DESC")
    fun getAllHoldings(): Flow<List<Holding>>

    @Query("SELECT * FROM holdings WHERE documentId = :documentId ORDER BY marketValue DESC")
    fun getHoldingsByDocument(documentId: Long): Flow<List<Holding>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoldings(holdings: List<Holding>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolding(holding: Holding): Long

    @Query("SELECT * FROM holdings WHERE ticker = :ticker AND documentId = :documentId LIMIT 1")
    suspend fun getHoldingByTickerAndDocument(ticker: String, documentId: Long): Holding?

    @Query("DELETE FROM holdings WHERE id = :id")
    suspend fun deleteHoldingById(id: Long)

    // Market Data
    @Query("SELECT * FROM market_data ORDER BY ticker ASC")
    fun getAllMarketData(): Flow<List<MarketData>>

    @Query("SELECT * FROM market_data WHERE documentId = :documentId ORDER BY ticker ASC")
    fun getMarketDataByDocument(documentId: Long): Flow<List<MarketData>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketData(marketData: List<MarketData>)

    // Recommendations
    @Query("SELECT * FROM recommendations ORDER BY ticker ASC")
    fun getAllRecommendations(): Flow<List<Recommendation>>

    @Query("SELECT * FROM recommendations WHERE documentId = :documentId ORDER BY ticker ASC")
    fun getRecommendationsByDocument(documentId: Long): Flow<List<Recommendation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecommendations(recommendations: List<Recommendation>)

    // Transaction to delete document and all its associated data
    @Transaction
    suspend fun deleteDocumentCascade(documentId: Long) {
        deleteHoldingsByDocumentId(documentId)
        deleteMarketDataByDocumentId(documentId)
        deleteRecommendationsByDocumentId(documentId)
        deleteDocumentById(documentId)
    }
}
