package com.smarttmessenger.communicationwindow.model

import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Whether the user's own communication window is closed, and when that can next change. Used by the
 * purple cloud in the chat list's top bar. The same rules as iOS's `SmarttWindowClosedCloud`.
 */
object WindowClosedState {

  /** Closed when at least one switched-on window has a schedule active at [now]. */
  fun isClosed(windows: List<CommunicationWindow>, now: ZonedDateTime): Boolean {
    return windows.any { window -> window.enabled && window.schedules.any { it.isCurrentlyActive(now) } }
  }

  /**
   * The next moment after [now] at which [isClosed] may change, or null when it never will (no
   * switched-on schedule). Schedules are active by day and minute, so their state can only change at
   * a start, at an end, or at midnight, when the day changes. Some of those moments change nothing (a
   * start on a day the schedule is off); re-checking at them costs nothing.
   */
  fun nextChange(windows: List<CommunicationWindow>, now: ZonedDateTime): ZonedDateTime? {
    val boundaries = windows
      .filter { it.enabled }
      .flatMap { it.schedules }
      .filter { it.enabled }
      .flatMap { listOf(it.start, it.end) }
      .toSet()
    if (boundaries.isEmpty()) return null

    val startOfMinute = now.truncatedTo(ChronoUnit.MINUTES)
    val today = now.toLocalDate()
    return (0L..1L)
      .flatMap { dayOffset ->
        (boundaries + 0).map { minute ->
          // Wall-clock times, so a daylight saving change doesn't shift the boundaries.
          ZonedDateTime.of(today.plusDays(dayOffset), LocalTime.of(minute / 60, minute % 60), now.zone)
        }
      }
      .filter { it.isAfter(startOfMinute) }
      .minOrNull()
  }
}
