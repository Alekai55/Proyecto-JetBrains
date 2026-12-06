package com.carcheck.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** The user's local calendar day: a refuel at 23:50 belongs to today, not to tomorrow in UTC. */
fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
