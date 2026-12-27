package com.telefam.company.core

/**
 * JNI bridge for Telefam's C++17 core logic engine (core-engine/src/telefam_core.cpp).
 * Automatically falls back to identical Kotlin logic when libtelefam_core.so is not bundled
 * (e.g., builds executed without Android NDK).
 */
object TelefamNativeBridge {
    val isNativeLoaded: Boolean = try {
        System.loadLibrary("telefam_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun nativeNormalizePhone(dialCode: String, rawPhone: String): String
    external fun nativeSanitizePlainText(input: String, maxLen: Int, allowNewlines: Boolean): String
    external fun nativeSanitizeUsername(input: String): String
    external fun nativeIsValidUsername(input: String): Boolean
    external fun nativeValidateAge13Plus(by: Int, bm: Int, bd: Int, ny: Int, nm: Int, nd: Int): Boolean
    external fun nativeSha256Hex(data: String): String
    external fun nativeBackoffMillis(attempt: Int): Long
    external fun nativeEvaluateContactsQuota(perMin: Int, perHour: Int, perDay: Int): Int
}
