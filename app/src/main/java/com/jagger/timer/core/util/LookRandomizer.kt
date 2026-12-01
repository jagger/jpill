// SPDX-License-Identifier: GPL-3.0-or-later
package com.jagger.timer.core.util

import com.jagger.timer.core.data.local.entity.stickerLook
import com.jagger.timer.core.data.repository.PillRepository
import com.jagger.timer.core.settings.AppSettings
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The v8 upgrade resets every medicine to the default look (a plain red circle). That looks like a flag and makes
 * every medicine identical, so once after the upgrade (and again after restoring a backup made before v8) each medicine
 * still on the default gets a random look that no other medicine has. Medicines the user gave a look are never touched.
 */
@Singleton
class LookRandomizer @Inject constructor(
    private val pillRepository: PillRepository,
    private val settings: AppSettings
) {
    suspend fun randomizeDefaultLooksOnce() {
        if (settings.looksRandomized) return
        val pills = pillRepository.getAllPillsIncludingArchived().first()
        val taken = pills.map { it.stickerLook() }.filterNot { it.sameAs(StickerLook.DEFAULT) }.toMutableList()
        pills.filter { it.stickerLook().sameAs(StickerLook.DEFAULT) }.forEach { pill ->
            val look = StickerLook.random(taken)
            taken += look
            pillRepository.updateLook(pill.id, look)
        }
        settings.looksRandomized = true
    }
}
