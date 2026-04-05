package com.lpginventory.data.util

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Abstractions for UUID, time, and device ID.
 * Makes repositories testable (inject fakes in tests).
 */

interface UuidProvider {
    fun generate(): String
}

class RealUuidProvider : UuidProvider {
    override fun generate(): String = UUID.randomUUID().toString()
}

interface TimeProvider {
    fun now(): String
}

class RealTimeProvider : TimeProvider {
    private val formatter = DateTimeFormatter.ISO_INSTANT
    override fun now(): String = Instant.now().atOffset(ZoneOffset.UTC).format(formatter)
}

interface DeviceInfo {
    fun getDeviceId(): String
}

/**
 * Uses Android's Settings.Secure.ANDROID_ID.
 * Injected via Hilt so it can be faked in tests.
 */
class RealDeviceInfo(private val androidId: String) : DeviceInfo {
    override fun getDeviceId(): String = androidId
}
