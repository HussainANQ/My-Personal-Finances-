package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.local.db.FinanceDatabase
import com.example.core.data.local.db.FinanceMigrations
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Builds a version 6 database (REAL money columns) by hand, opens it through Room with the real
 * migrations and checks that the data was converted and that Room accepts the resulting schema.
 * Room validates every table, column, index and foreign key against the entities on open, so a
 * mistake in the migration SQL fails here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FinanceMigrationTest {

  private val context: Context get() = ApplicationProvider.getApplicationContext()
  private val dbName = "migration_test.db"

  @Before
  fun setUp() {
    context.deleteDatabase(dbName)
  }

  @After
  fun tearDown() {
    context.deleteDatabase(dbName)
  }

  /** Tables and indices that did not change between version 6 and 7, taken from Room itself. */
  private fun unchangedSchemaSql(): List<String> {
    val reference = Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java).build()
    try {
      val db = reference.openHelper.writableDatabase
      val statements = mutableListOf<String>()
      db.query(
        "SELECT sql FROM sqlite_master WHERE sql IS NOT NULL " +
          "AND tbl_name IN ('categories', 'subcategories', 'wallets')"
      ).use { cursor ->
        while (cursor.moveToNext()) statements += cursor.getString(0)
      }
      return statements
    } finally {
      reference.close()
    }
  }

  private fun createVersion6Database() {
    val path = context.getDatabasePath(dbName)
    path.parentFile?.mkdirs()
    val legacy = SQLiteDatabase.openOrCreateDatabase(path, null)
    try {
      unchangedSchemaSql().forEach(legacy::execSQL)
      legacy.execSQL(
        "CREATE TABLE `incomes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
          "`amount` REAL NOT NULL, `currency_iso` TEXT NOT NULL, `source_name` TEXT NOT NULL, " +
          "`category_id` INTEGER, `subcategory_id` INTEGER, `wallet_id` INTEGER, `transaction_id` TEXT NOT NULL, " +
          "`is_recurring` INTEGER NOT NULL, `frequency` TEXT NOT NULL, `date_epoch_millis` INTEGER NOT NULL, " +
          "`notes` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
      )
      legacy.execSQL(
        "CREATE TABLE `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
          "`amount` REAL NOT NULL, `currency_iso` TEXT NOT NULL, `category_id` INTEGER NOT NULL, " +
          "`subcategory_id` INTEGER, `wallet_id` INTEGER, `transaction_id` TEXT NOT NULL, " +
          "`date_epoch_millis` INTEGER NOT NULL, `receipt_uri` TEXT, `notes` TEXT NOT NULL, " +
          "`is_deleted` INTEGER NOT NULL, `deleted_at` INTEGER, `created_at` INTEGER NOT NULL)"
      )
      legacy.execSQL(
        "CREATE TABLE `debts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`counterparty_name` TEXT NOT NULL, `type` TEXT NOT NULL, `principal_amount` REAL NOT NULL, " +
          "`remaining_amount` REAL NOT NULL, `currency_iso` TEXT NOT NULL, " +
          "`due_date_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `is_settled` INTEGER NOT NULL, " +
          "`created_at` INTEGER NOT NULL)"
      )
      legacy.execSQL(
        "CREATE TABLE `debt_installments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`debt_id` INTEGER NOT NULL, `payment_amount` REAL NOT NULL, `paid_at_epoch_millis` INTEGER NOT NULL, " +
          "`note` TEXT NOT NULL, FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) " +
          "ON UPDATE NO ACTION ON DELETE CASCADE)"
      )
      legacy.execSQL(
        "CREATE TABLE `wallet_balances` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`wallet_id` INTEGER NOT NULL, `currency_iso` TEXT NOT NULL, `initial_balance` REAL NOT NULL)"
      )
      legacy.execSQL(
        "CREATE TABLE `wallet_transfers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
          "`wallet_id` INTEGER NOT NULL, `destination_wallet_id` INTEGER, `movement_type` TEXT NOT NULL, " +
          "`amount` REAL NOT NULL, `currency_iso` TEXT NOT NULL, `target_currency_iso` TEXT NOT NULL, " +
          "`target_amount` REAL NOT NULL, `exchange_rate` REAL NOT NULL, `platform_name` TEXT NOT NULL, " +
          "`counterparty_name` TEXT NOT NULL, `transaction_id` TEXT NOT NULL, " +
          "`date_epoch_millis` INTEGER NOT NULL, `notes` TEXT NOT NULL, `created_at` INTEGER NOT NULL)"
      )
      // Old indices, as they existed in version 6.
      legacy.execSQL("CREATE INDEX `index_incomes_wallet_id` ON `incomes` (`wallet_id`)")
      legacy.execSQL("CREATE INDEX `index_debt_installments_debt_id` ON `debt_installments` (`debt_id`)")
      legacy.execSQL(
        "CREATE UNIQUE INDEX `index_wallet_balances_wallet_id_currency_iso` " +
          "ON `wallet_balances` (`wallet_id`, `currency_iso`)"
      )

      legacy.execSQL(
        "INSERT INTO incomes VALUES (1, 'Salary', 1234.5678, 'SAR', '', NULL, NULL, NULL, '', 0, 'ONE_TIME', 1000, '', 1000)"
      )
      legacy.execSQL(
        "INSERT INTO incomes VALUES (2, 'Gift', 0.3, 'SAR', '', NULL, NULL, NULL, '', 0, 'ONE_TIME', 2000, '', 2000)"
      )
      legacy.execSQL(
        "INSERT INTO expenses VALUES (1, 'Lunch', 12.5, 'SAR', 1, NULL, NULL, '', 3000, NULL, '', 0, NULL, 3000)"
      )
      legacy.execSQL("INSERT INTO debts VALUES (1, 'Ali', 'DEBT_OWED', 1000.0, 400.25, 'SAR', 4000, '', 0, 4000)")
      legacy.execSQL("INSERT INTO debt_installments VALUES (1, 1, 599.75, 5000, '')")
      // An installment whose debt is gone must be dropped instead of breaking the migration.
      legacy.execSQL("PRAGMA foreign_keys = OFF")
      legacy.execSQL("INSERT INTO debt_installments VALUES (2, 99, 5.0, 5000, '')")
      legacy.execSQL("INSERT INTO wallet_balances VALUES (1, 1, 'SAR', 250.25)")
      legacy.execSQL(
        "INSERT INTO wallet_transfers VALUES (1, 1, NULL, 'EXCHANGE', 100.0, 'USD', 'SAR', 375.0, 3.75, '', '', '', 6000, '', 6000)"
      )
      legacy.version = 6
    } finally {
      legacy.close()
    }
  }

  private fun SupportSQLiteDatabase.longs(sql: String): List<Long> =
    query(sql).use { cursor ->
      buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) }
    }

  private fun SupportSQLiteDatabase.strings(sql: String): List<String> =
    query(sql).use { cursor ->
      buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
    }

  @Test
  fun `migration 6 to 7 converts money to exact integer units and keeps every row`() {
    createVersion6Database()

    val room = Room.databaseBuilder(context, FinanceDatabase::class.java, dbName)
      .addMigrations(*FinanceMigrations.ALL)
      .build()
    try {
      // Opening runs the migration, then Room validates the whole schema against the entities.
      val db = room.openHelper.writableDatabase

      assertEquals(listOf(12_345_678L, 3_000L), db.longs("SELECT amount_e4 FROM incomes ORDER BY id"))
      assertEquals(listOf(125_000L), db.longs("SELECT amount_e4 FROM expenses"))
      assertEquals(listOf(10_000_000L), db.longs("SELECT principal_amount_e4 FROM debts"))
      assertEquals(listOf(4_002_500L), db.longs("SELECT remaining_amount_e4 FROM debts"))
      assertEquals(listOf(2_502_500L), db.longs("SELECT initial_balance_e4 FROM wallet_balances"))
      assertEquals(listOf(1_000_000L), db.longs("SELECT amount_e4 FROM wallet_transfers"))
      assertEquals(listOf(3_750_000L), db.longs("SELECT target_amount_e4 FROM wallet_transfers"))

      // Real integers now, not floating point numbers.
      assertEquals(listOf("integer"), db.strings("SELECT DISTINCT typeof(amount_e4) FROM incomes"))

      // Exchange rate is a ratio and stays a REAL.
      assertEquals(listOf("real"), db.strings("SELECT typeof(exchange_rate) FROM wallet_transfers"))

      // Valid installment kept, orphan installment dropped.
      assertEquals(listOf(5_997_500L), db.longs("SELECT payment_amount_e4 FROM debt_installments"))

      // The cascading foreign key still works after the rebuild.
      db.execSQL("PRAGMA foreign_keys = ON")
      db.execSQL("DELETE FROM debts WHERE id = 1")
      assertEquals(listOf(0L), db.longs("SELECT COUNT(*) FROM debt_installments"))
    } finally {
      room.close()
    }
  }
}
