package com.example.screentimerbar

internal data class ScreenStateChange(val timeMillis: Long, val interactive: Boolean)

internal fun screenOnMillis(
    startMillis: Long,
    endMillis: Long,
    changes: Sequence<ScreenStateChange>
): Long {
    var interactive = false
    var intervalStart = startMillis
    var total = 0L
    for (change in changes) {
        val time = change.timeMillis.coerceIn(startMillis, endMillis)
        if (change.interactive && !interactive) {
            intervalStart = time
            interactive = true
        } else if (!change.interactive && interactive) {
            total += time - intervalStart
            interactive = false
        }
    }
    if (interactive) total += endMillis - intervalStart
    return total
}
