package com.jatm.callfilter.ui

import com.jatm.callfilter.data.BlockedCallEntity
import java.text.DateFormat
import java.util.Date

fun historyItemKey(call: BlockedCallEntity, index: Int): String =
    if (call.id > 0) "blocked-call-${call.id}" else "blocked-call-fallback-$index-${call.timestamp}-${call.phoneNumber}"

fun formatBlockedCallTimestamp(timestamp: Long, dateFormat: DateFormat = DateFormat.getDateTimeInstance()): String =
    try {
        if (timestamp <= 0L) "Unknown time" else dateFormat.format(Date(timestamp))
    } catch (_: Exception) {
        "Unknown time"
    }
