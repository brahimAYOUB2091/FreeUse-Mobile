package com.freeuse.mobile.domain

/** Explains how the reminder's immutable-by-default IANA zone was selected. */
enum class ZoneSelectionSource {
    USER_SPECIFIED,
    DEVICE_DEFAULT,
    MANUAL_PICKER
}
