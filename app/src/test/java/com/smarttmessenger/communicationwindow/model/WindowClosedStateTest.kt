package com.smarttmessenger.communicationwindow.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WindowClosedStateTest {

  private val zone = ZoneId.of("Europe/Madrid")

  // 2026-12-02 is a Wednesday.
  private fun at(day: Int, hour: Int, minute: Int, second: Int = 0): ZonedDateTime {
    return ZonedDateTime.of(2026, 12, day, hour, minute, second, 0, zone)
  }

  private fun window(vararg schedules: CommunicationWindowSchedule, enabled: Boolean = true): CommunicationWindow {
    return CommunicationWindow(windowId = "w", enabled = enabled, schedules = schedules.toList())
  }

  private val workHours = CommunicationWindowSchedule(start = 9 * 60, end = 17 * 60, daysEnabled = setOf(1, 2, 3, 4, 5))

  @Test
  fun `closed inside a schedule, open outside it`() {
    val windows = listOf(window(workHours))
    assertTrue(WindowClosedState.isClosed(windows, at(2, 9, 0)))
    assertTrue(WindowClosedState.isClosed(windows, at(2, 16, 59)))
    assertFalse(WindowClosedState.isClosed(windows, at(2, 17, 0)))
    assertFalse(WindowClosedState.isClosed(windows, at(2, 8, 59)))
  }

  @Test
  fun `a switched-off window or schedule never closes`() {
    assertFalse(WindowClosedState.isClosed(listOf(window(workHours, enabled = false)), at(2, 10, 0)))
    assertFalse(WindowClosedState.isClosed(listOf(window(workHours.copy(enabled = false))), at(2, 10, 0)))
  }

  @Test
  fun `one closed window is enough`() {
    val evening = CommunicationWindowSchedule(start = 20 * 60, end = 22 * 60, daysEnabled = (1..7).toSet())
    val windows = listOf(window(workHours), window(evening))
    assertTrue(WindowClosedState.isClosed(windows, at(2, 21, 0)))
  }

  @Test
  fun `a period that runs past midnight`() {
    val night = CommunicationWindowSchedule(start = 22 * 60, end = 6 * 60, daysEnabled = (1..7).toSet())
    val windows = listOf(window(night))
    assertTrue(WindowClosedState.isClosed(windows, at(2, 23, 0)))
    assertTrue(WindowClosedState.isClosed(windows, at(3, 5, 59)))
    assertFalse(WindowClosedState.isClosed(windows, at(3, 6, 0)))
    assertEquals(at(3, 0, 0), WindowClosedState.nextChange(windows, at(2, 23, 0)))
    assertEquals(at(3, 6, 0), WindowClosedState.nextChange(windows, at(3, 0, 0)))
  }

  @Test
  fun `next change is the next start, end or midnight`() {
    val windows = listOf(window(workHours))
    assertEquals(at(2, 9, 0), WindowClosedState.nextChange(windows, at(2, 8, 30)))
    assertEquals(at(2, 17, 0), WindowClosedState.nextChange(windows, at(2, 9, 0)))
    assertEquals(at(3, 0, 0), WindowClosedState.nextChange(windows, at(2, 17, 0)))
  }

  @Test
  fun `next change is after the current minute`() {
    val windows = listOf(window(workHours))
    assertEquals(at(2, 17, 0), WindowClosedState.nextChange(windows, at(2, 9, 0, 30)))
  }

  @Test
  fun `no switched-on schedule means no next change`() {
    assertNull(WindowClosedState.nextChange(emptyList(), at(2, 10, 0)))
    assertNull(WindowClosedState.nextChange(listOf(window(workHours, enabled = false)), at(2, 10, 0)))
    assertNull(WindowClosedState.nextChange(listOf(window(workHours.copy(enabled = false))), at(2, 10, 0)))
  }
}
