package com.carcheck.domain

import kotlinx.datetime.LocalDate

/** Days after the last export before the app reminds the user again. */
const val BACKUP_REMINDER_DAYS = 30

/**
 * Whether to remind the user to export a backup: only when there is something to lose
 * and the last export is missing or [BACKUP_REMINDER_DAYS] old.
 */
fun Garage.isBackupDue(today: LocalDate): Boolean {
    if (isEmpty) return false
    val last = lastBackup ?: return true
    return daysSince(last, today) >= BACKUP_REMINDER_DAYS
}
