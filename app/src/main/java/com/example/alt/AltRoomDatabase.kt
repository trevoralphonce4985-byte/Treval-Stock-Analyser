package com.example.alt

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alt_portfolio_stocks")
data class AltPortfolioStockEntity(
    @PrimaryKey val symbol: String,
    val name: String,
    val sector: String,
    val currentPrice: Double,
    val shares: Double,
    val targetPrice: Double,
    val expectedReturn: Double,
    val allocationPercentage: Double
)

@Entity(tableName = "alt_fundamental_metrics")
data class AltFundamentalMetricEntity(
    @PrimaryKey val symbol: String,
    val revenueTTM: Double,
    val netIncomeTTM: Double,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val shareholdersEquity: Double,
    val sharesOutstanding: Double,
    val freeCashFlowTTM: Double,
    val dividendPerShare: Double,
    val bookValuePerShare: Double,
    val earningsPerShare: Double,
    val freeCashFlowPerShare: Double,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Dao
interface AltDataDao {
    @Query("SELECT * FROM alt_portfolio_stocks ORDER BY symbol ASC")
    fun getAllPortfolioStocks(): Flow<List<AltPortfolioStockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolioStock(stock: AltPortfolioStockEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolioStocks(stocks: List<AltPortfolioStockEntity>)

    @Query("DELETE FROM alt_portfolio_stocks WHERE symbol = :symbol")
    suspend fun deletePortfolioStock(symbol: String)

    @Query("DELETE FROM alt_portfolio_stocks")
    suspend fun clearPortfolioStocks()

    @Query("SELECT * FROM alt_fundamental_metrics WHERE symbol = :symbol")
    suspend fun getFundamentalMetrics(symbol: String): AltFundamentalMetricEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFundamentalMetrics(metrics: AltFundamentalMetricEntity)
}

@Database(
    entities = [AltPortfolioStockEntity::class, AltFundamentalMetricEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AltRoomDatabase : RoomDatabase() {
    abstract fun altDataDao(): AltDataDao

    companion object {
        @Volatile
        private var INSTANCE: AltRoomDatabase? = null

        fun getDatabase(context: Context): AltRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AltRoomDatabase::class.java,
                    "alt_quant_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
