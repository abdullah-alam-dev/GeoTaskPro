package com.example.geotaskpro.service

/**
 * Decides when a task reminder should fire.
 *
 * A reminder fires once when the user comes within [NOTIFY_RADIUS_METERS] of a task.
 * It re-arms only after the user moves beyond [RESET_RADIUS_METERS]. The gap between
 * the two radii (hysteresis) prevents repeated notifications from GPS jitter at the boundary.
 */
object ReminderPolicy {

    const val NOTIFY_RADIUS_METERS = 2500
    const val RESET_RADIUS_METERS = 3000

    enum class Action { NOTIFY, RESET, NONE }

    fun evaluate(distanceMeters: Int, alreadyNotified: Boolean): Action = when {
        distanceMeters <= NOTIFY_RADIUS_METERS && !alreadyNotified -> Action.NOTIFY
        distanceMeters > RESET_RADIUS_METERS && alreadyNotified -> Action.RESET
        else -> Action.NONE
    }
}
