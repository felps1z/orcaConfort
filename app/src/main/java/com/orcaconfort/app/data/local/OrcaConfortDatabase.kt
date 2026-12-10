package com.orcaconfort.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.orcaconfort.app.data.local.converter.OrcaConfortTypeConverters
import com.orcaconfort.app.data.local.dao.CatalogDao
import com.orcaconfort.app.data.local.dao.QuoteDao
import com.orcaconfort.app.data.local.dao.WorkshopProfileDao
import com.orcaconfort.app.data.local.entity.MaterialCatalogEntity
import com.orcaconfort.app.data.local.entity.QuoteEntity
import com.orcaconfort.app.data.local.entity.QuoteItemEntity
import com.orcaconfort.app.data.local.entity.QuotePieceEntity
import com.orcaconfort.app.data.local.entity.WorkshopProfileEntity

/**
 * Banco de dados local Room do OrçaConfort.
 *
 * GUIA RÁPIDO DE EVOLUÇÃO DO ESQUEMA:
 * - Sempre adicione novas colunas com `@ColumnInfo(defaultValue = ...)` e uma [Migration]
 *   correspondente para preservar orçamentos já salvos no aparelho do cliente.
 */
@Database(
    entities = [
        MaterialCatalogEntity::class,
        QuoteEntity::class,
        QuoteItemEntity::class,
        QuotePieceEntity::class,
        WorkshopProfileEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(OrcaConfortTypeConverters::class)
abstract class OrcaConfortDatabase : RoomDatabase() {

    abstract fun catalogDao(): CatalogDao
    abstract fun quoteDao(): QuoteDao
    abstract fun workshopProfileDao(): WorkshopProfileDao

    companion object {
        const val DATABASE_NAME = "orcaconfort.db"

        /**
         * Migração 1 -> 2: inclui tecido, fibra e pés no checklist de substituição da reforma,
         * preservando todos os orçamentos já salvos no dispositivo.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE quotes ADD COLUMN reform_replaceFabric INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE quotes ADD COLUMN reform_replaceFiber INTEGER NOT NULL DEFAULT 0",
                )
                db.execSQL(
                    "ALTER TABLE quotes ADD COLUMN reform_replaceFeet INTEGER NOT NULL DEFAULT 0",
                )
            }
        }
    }
}
