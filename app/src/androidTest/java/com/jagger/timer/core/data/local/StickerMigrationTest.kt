// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** v7 -> v8 resets every medicine's look to the default sticker (red circle, no border) and touches nothing else. */
@RunWith(AndroidJUnit4::class)
class StickerMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    private val red = -1754827

    @Test
    fun migrate7To8_resetsLooksAndKeepsEverythingElse() {
        helper.createDatabase("sticker-mig", 7).apply {
            execSQL("INSERT INTO pills (id, name, dosage, unit, color, icon) VALUES (1, 'Alpha', '10', 'mg', -10000000, 'vaccines')")
            execSQL("INSERT INTO pills (id, name, dosage, unit, color, icon) VALUES (2, 'Beta', '5', 'mg', -2000000, NULL)")
            execSQL("INSERT INTO dose_logs (id, pillId, scheduleId, timestamp, status, note, amount) VALUES (1, 1, NULL, 1000, 'TAKEN', 'kept', 10.0)")
            close()
        }

        val db = helper.runMigrationsAndValidate("sticker-mig", 8, true, AppDatabase.MIGRATION_7_8)

        db.query("SELECT id, name, dosage, color, icon, border, borderColor FROM pills ORDER BY id").use {
            assert(it.moveToFirst())
            assertEquals("Alpha", it.getString(1)); assertEquals("10", it.getString(2))
            assertEquals(red, it.getInt(3)); assertEquals("circle", it.getString(4))
            assertEquals("none", it.getString(5)); assertEquals(red, it.getInt(6))
            assert(it.moveToNext())
            assertEquals("Beta", it.getString(1))
            assertEquals(red, it.getInt(3)); assertEquals("circle", it.getString(4))
            assertEquals("none", it.getString(5)); assertEquals(red, it.getInt(6))
        }
        db.query("SELECT pillId, status, note, amount FROM dose_logs WHERE id = 1").use {
            assert(it.moveToFirst())
            assertEquals(1, it.getInt(0)); assertEquals("TAKEN", it.getString(1))
            assertEquals("kept", it.getString(2)); assertEquals(10.0, it.getDouble(3), 0.0)
        }
        db.close()
    }
}
