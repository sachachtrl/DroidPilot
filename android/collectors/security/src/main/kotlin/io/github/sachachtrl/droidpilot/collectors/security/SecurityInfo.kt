package io.github.sachachtrl.droidpilot.collectors.security

import io.github.sachachtrl.droidpilot.core.Reading

data class SecurityInfo(
    val developerOptions: Reading<Boolean>,
    val usbDebugging: Reading<Boolean>,
    /** Whether the current user has a PIN, pattern or password. */
    val screenLock: Reading<Boolean>,
    val storageEncrypted: Reading<Boolean>,
)
