package com.example.core.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room migrations for `shouny_finance.db`.
 *
 * Migrations are frozen history: never edit one after it shipped, and never reference app constants
 * (such as `Money.SCALE`) from inside one. Every schema change needs a new migration here; the app no
 * longer falls back to wiping the database (see `DatabaseModule`).
 */
object FinanceMigrations {

    val MIGRATION_5_6: Migration = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN target_currency_iso TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN target_amount REAL NOT NULL DEFAULT 0.0")
            db.execSQL("ALTER TABLE wallet_transfers ADD COLUMN exchange_rate REAL NOT NULL DEFAULT 0.0")
        }
    }

    /**
     * Version 6 stored money as `REAL` (Double) columns; version 7 stores exact integer units of
     * 1/10,000 of the currency unit in `*_e4` `INTEGER` columns. SQLite cannot change a column's type
     * in place, so each affected table is rebuilt and every amount is converted with
     * `CAST(ROUND(value * 10000) AS INTEGER)`.
     */
    val MIGRATION_6_7: Migration = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // 1. Copy every row, already converted, into scratch tables that have no foreign keys.
            MONEY_TABLES.forEach { table ->
                db.execSQL("DROP TABLE IF EXISTS `$SCRATCH_PREFIX${table.name}`")
                db.execSQL(
                    "CREATE TABLE `$SCRATCH_PREFIX${table.name}` AS SELECT ${table.selectList()} FROM `${table.name}`"
                )
            }
            // 2. Drop the old tables, children first so no cascade can touch rows we still need.
            MONEY_TABLES.asReversed().forEach { table ->
                db.execSQL("DROP TABLE `${table.name}`")
            }
            // 3. Recreate them with the exact version 7 schema, restore the rows and rebuild indices.
            MONEY_TABLES.forEach { table ->
                db.execSQL(table.createSql)
                db.execSQL(
                    "INSERT INTO `${table.name}` (${table.columnList()}) " +
                        "SELECT ${table.columnList()} FROM `$SCRATCH_PREFIX${table.name}`" +
                        (table.restoreWhere?.let { " WHERE $it" } ?: "")
                )
                table.indexSql.forEach { sql -> db.execSQL(sql) }
                db.execSQL("DROP TABLE `$SCRATCH_PREFIX${table.name}`")
            }
        }
    }

    /** Every migration, in order. Room chains them (for example 5 -> 6 -> 7). */
    val ALL: Array<Migration> = arrayOf(MIGRATION_5_6, MIGRATION_6_7)

    private const val SCRATCH_PREFIX = "_migrating_"

    /** One table rebuilt by [MIGRATION_6_7]. [renamedMoney] maps the new column name to the old REAL one. */
    private class RebuiltTable(
        val name: String,
        val columns: List<String>,
        val renamedMoney: Map<String, String>,
        val createSql: String,
        val indexSql: List<String>,
        val restoreWhere: String? = null
    ) {
        fun columnList(): String = columns.joinToString(", ") { "`$it`" }

        fun selectList(): String = columns.joinToString(", ") { column ->
            val oldMoneyColumn = renamedMoney[column]
            if (oldMoneyColumn != null) {
                // 10000 is the version 7 scale, written as a literal on purpose (see class docs).
                "CAST(ROUND(`$oldMoneyColumn` * 10000) AS INTEGER) AS `$column`"
            } else {
                "`$column`"
            }
        }
    }

    // Order matters: parents before children (debts before debt_installments).
    private val MONEY_TABLES: List<RebuiltTable> = listOf(
        RebuiltTable(
            name = "incomes",
            columns = listOf(
                "id", "title", "amount_e4", "currency_iso", "source_name", "category_id",
                "subcategory_id", "wallet_id", "transaction_id", "is_recurring", "frequency",
                "date_epoch_millis", "notes", "created_at"
            ),
            renamedMoney = mapOf("amount_e4" to "amount"),
            createSql = "CREATE TABLE IF NOT EXISTS `incomes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                "`amount_e4` INTEGER NOT NULL, `currency_iso` TEXT NOT NULL, `source_name` TEXT NOT NULL, " +
                "`category_id` INTEGER, `subcategory_id` INTEGER, `wallet_id` INTEGER, " +
                "`transaction_id` TEXT NOT NULL, `is_recurring` INTEGER NOT NULL, `frequency` TEXT NOT NULL, " +
                "`date_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_incomes_date_epoch_millis` ON `incomes` (`date_epoch_millis`)",
                "CREATE INDEX IF NOT EXISTS `index_incomes_is_recurring` ON `incomes` (`is_recurring`)",
                "CREATE INDEX IF NOT EXISTS `index_incomes_category_id` ON `incomes` (`category_id`)",
                "CREATE INDEX IF NOT EXISTS `index_incomes_subcategory_id` ON `incomes` (`subcategory_id`)",
                "CREATE INDEX IF NOT EXISTS `index_incomes_wallet_id` ON `incomes` (`wallet_id`)"
            )
        ),
        RebuiltTable(
            name = "expenses",
            columns = listOf(
                "id", "title", "amount_e4", "currency_iso", "category_id", "subcategory_id", "wallet_id",
                "transaction_id", "date_epoch_millis", "receipt_uri", "notes", "is_deleted", "deleted_at",
                "created_at"
            ),
            renamedMoney = mapOf("amount_e4" to "amount"),
            createSql = "CREATE TABLE IF NOT EXISTS `expenses` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                "`amount_e4` INTEGER NOT NULL, `currency_iso` TEXT NOT NULL, `category_id` INTEGER NOT NULL, " +
                "`subcategory_id` INTEGER, `wallet_id` INTEGER, `transaction_id` TEXT NOT NULL, " +
                "`date_epoch_millis` INTEGER NOT NULL, `receipt_uri` TEXT, `notes` TEXT NOT NULL, " +
                "`is_deleted` INTEGER NOT NULL, `deleted_at` INTEGER, `created_at` INTEGER NOT NULL)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_expenses_is_deleted_date_epoch_millis` " +
                    "ON `expenses` (`is_deleted`, `date_epoch_millis`)",
                "CREATE INDEX IF NOT EXISTS `index_expenses_category_id` ON `expenses` (`category_id`)",
                "CREATE INDEX IF NOT EXISTS `index_expenses_subcategory_id` ON `expenses` (`subcategory_id`)",
                "CREATE INDEX IF NOT EXISTS `index_expenses_wallet_id` ON `expenses` (`wallet_id`)"
            )
        ),
        RebuiltTable(
            name = "debts",
            columns = listOf(
                "id", "counterparty_name", "type", "principal_amount_e4", "remaining_amount_e4",
                "currency_iso", "due_date_epoch_millis", "notes", "is_settled", "created_at"
            ),
            renamedMoney = mapOf(
                "principal_amount_e4" to "principal_amount",
                "remaining_amount_e4" to "remaining_amount"
            ),
            createSql = "CREATE TABLE IF NOT EXISTS `debts` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `counterparty_name` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, `principal_amount_e4` INTEGER NOT NULL, " +
                "`remaining_amount_e4` INTEGER NOT NULL, `currency_iso` TEXT NOT NULL, " +
                "`due_date_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, " +
                "`is_settled` INTEGER NOT NULL, `created_at` INTEGER NOT NULL)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_debts_type_is_settled` ON `debts` (`type`, `is_settled`)",
                "CREATE INDEX IF NOT EXISTS `index_debts_due_date_epoch_millis` ON `debts` (`due_date_epoch_millis`)"
            )
        ),
        RebuiltTable(
            name = "debt_installments",
            columns = listOf("id", "debt_id", "payment_amount_e4", "paid_at_epoch_millis", "note"),
            renamedMoney = mapOf("payment_amount_e4" to "payment_amount"),
            createSql = "CREATE TABLE IF NOT EXISTS `debt_installments` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `debt_id` INTEGER NOT NULL, " +
                "`payment_amount_e4` INTEGER NOT NULL, `paid_at_epoch_millis` INTEGER NOT NULL, " +
                "`note` TEXT NOT NULL, FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_debt_installments_debt_id` ON `debt_installments` (`debt_id`)"
            ),
            // The foreign key would reject installments whose debt no longer exists.
            restoreWhere = "`debt_id` IN (SELECT `id` FROM `debts`)"
        ),
        RebuiltTable(
            name = "wallet_balances",
            columns = listOf("id", "wallet_id", "currency_iso", "initial_balance_e4"),
            renamedMoney = mapOf("initial_balance_e4" to "initial_balance"),
            createSql = "CREATE TABLE IF NOT EXISTS `wallet_balances` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `wallet_id` INTEGER NOT NULL, " +
                "`currency_iso` TEXT NOT NULL, `initial_balance_e4` INTEGER NOT NULL)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_wallet_balances_wallet_id` ON `wallet_balances` (`wallet_id`)",
                "CREATE INDEX IF NOT EXISTS `index_wallet_balances_currency_iso` ON `wallet_balances` (`currency_iso`)",
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_wallet_balances_wallet_id_currency_iso` " +
                    "ON `wallet_balances` (`wallet_id`, `currency_iso`)"
            )
        ),
        RebuiltTable(
            name = "wallet_transfers",
            columns = listOf(
                "id", "wallet_id", "destination_wallet_id", "movement_type", "amount_e4", "currency_iso",
                "target_currency_iso", "target_amount_e4", "exchange_rate", "platform_name",
                "counterparty_name", "transaction_id", "date_epoch_millis", "notes", "created_at"
            ),
            renamedMoney = mapOf("amount_e4" to "amount", "target_amount_e4" to "target_amount"),
            createSql = "CREATE TABLE IF NOT EXISTS `wallet_transfers` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `wallet_id` INTEGER NOT NULL, " +
                "`destination_wallet_id` INTEGER, `movement_type` TEXT NOT NULL, " +
                "`amount_e4` INTEGER NOT NULL, `currency_iso` TEXT NOT NULL, " +
                "`target_currency_iso` TEXT NOT NULL, `target_amount_e4` INTEGER NOT NULL, " +
                "`exchange_rate` REAL NOT NULL, `platform_name` TEXT NOT NULL, " +
                "`counterparty_name` TEXT NOT NULL, `transaction_id` TEXT NOT NULL, " +
                "`date_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at` INTEGER NOT NULL)",
            indexSql = listOf(
                "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_wallet_id` ON `wallet_transfers` (`wallet_id`)",
                "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_destination_wallet_id` " +
                    "ON `wallet_transfers` (`destination_wallet_id`)",
                "CREATE INDEX IF NOT EXISTS `index_wallet_transfers_date_epoch_millis` " +
                    "ON `wallet_transfers` (`date_epoch_millis`)"
            )
        )
    )
}
