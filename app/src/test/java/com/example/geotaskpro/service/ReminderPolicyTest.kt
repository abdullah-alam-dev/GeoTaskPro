package com.example.geotaskpro.service

import com.example.geotaskpro.service.ReminderPolicy.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderPolicyTest {

    @Test
    fun `notifies when inside radius and not yet notified`() {
        assertEquals(Action.NOTIFY, ReminderPolicy.evaluate(100, alreadyNotified = false))
    }

    @Test
    fun `notifies exactly at the notify radius`() {
        assertEquals(Action.NOTIFY, ReminderPolicy.evaluate(ReminderPolicy.NOTIFY_RADIUS_METERS, false))
    }

    @Test
    fun `does not notify twice while still inside radius`() {
        assertEquals(Action.NONE, ReminderPolicy.evaluate(100, alreadyNotified = true))
    }

    @Test
    fun `does nothing in the hysteresis band`() {
        assertEquals(Action.NONE, ReminderPolicy.evaluate(2800, alreadyNotified = true))
        assertEquals(Action.NONE, ReminderPolicy.evaluate(2800, alreadyNotified = false))
    }

    @Test
    fun `re-arms after moving beyond the reset radius`() {
        assertEquals(Action.RESET, ReminderPolicy.evaluate(3001, alreadyNotified = true))
    }

    @Test
    fun `nothing to reset when far away and never notified`() {
        assertEquals(Action.NONE, ReminderPolicy.evaluate(10_000, alreadyNotified = false))
    }
}
