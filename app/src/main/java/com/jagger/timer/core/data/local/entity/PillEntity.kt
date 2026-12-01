// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Amount taken per dose in [PillEntity.unit]: strength ([PillEntity.dosage]) x [PillEntity.tabletsPerDose].
 * Null if the strength isn't a plain number (e.g. "1/2").
 */
/** The medicine's sticker look (unknown stored values fall back to the default pieces). */
fun PillEntity.stickerLook(): com.jagger.timer.core.util.StickerLook =
    com.jagger.timer.core.util.StickerLook.fromStored(border, borderColor, icon, color)

fun PillEntity.doseAmount(): Double? = dosage.trim().toDoubleOrNull()?.let { it * tabletsPerDose }

@Entity(tableName = "pills", indices = [Index(value = ["nfcTagId"], unique = true)])
data class PillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val unit: String, // e.g., "mg", "pill", "ml"
    /** Color of the symbol on the medicine's sticker look (ARGB, one of [com.jagger.timer.core.util.StickerColor]). */
    val color: Int,
    /** Symbol key ([com.jagger.timer.core.util.StickerIcon.key]); null or unknown shows a circle. */
    val icon: String? = null,
    // --- Sticker look (DB v8) ---
    /** Frame key ([com.jagger.timer.core.util.StickerBorder.key]) around the symbol. */
    @ColumnInfo(defaultValue = "'none'")
    val border: String = "none",
    /** Color of the frame (ARGB, one of [com.jagger.timer.core.util.StickerColor]); ignored when [border] is "none". */
    @ColumnInfo(defaultValue = "-1754827")
    val borderColor: Int = -1754827,
    /** As-needed (OTC-style) pill: no schedule/alarms, driven by a cooldown timer instead. */
    @ColumnInfo(defaultValue = "0")
    val asNeeded: Boolean = false,
    /** Minimum wait between doses, in minutes (as-needed pills). */
    val minIntervalMinutes: Int? = null,
    /** Rolling 24h cap: dose count if [maxIsDoses], else total amount in [unit]. */
    val maxPer24h: Int? = null,
    @ColumnInfo(defaultValue = "0")
    val maxIsDoses: Boolean = false,
    /** Id of the catalog entry (OTC or prescription) this pill was created from, if any. */
    val catalogId: String? = null,

    // --- Prescriptions (DB v3) ---
    @ColumnInfo(defaultValue = "0")
    val isPrescription: Boolean = false,
    /** Tablets/units taken per dose. [dosage] is the strength of one tablet. */
    @ColumnInfo(defaultValue = "1.0")
    val tabletsPerDose: Double = 1.0,
    /** Tablets/units on hand; null = not tracking supply. Decremented when a dose is logged as taken. */
    val supplyCount: Double? = null,
    /** Send the refill reminder when this many days of supply remain. */
    @ColumnInfo(defaultValue = "7")
    val refillThresholdDays: Int = 7,
    /** Food/timing notes, e.g. "With food". */
    val instructions: String? = null,
    val prescriber: String? = null,
    val pharmacy: String? = null,
    val rxNumber: String? = null,

    // --- Archive (DB v4) ---
    /** Archived pills are hidden and stop all reminders, but keep their schedules and dose history. */
    @ColumnInfo(defaultValue = "0")
    val isArchived: Boolean = false,
    val archivedAt: Long? = null,

    // --- Ingredients (DB v6) ---
    /** Normalized active ingredients joined by "|" (e.g. "acetaminophen|dextromethorphan"); null = unknown. */
    val ingredients: String? = null,

    // --- NFC tag (DB v7) ---
    /** Random id written on this medicine's NFC sticker (see NfcTagUri); null = no tag. Unique across medicines. */
    val nfcTagId: String? = null
)
