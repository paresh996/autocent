package com.pennywiseai.tracker.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * Returns the installed APK's package name and signing certificate SHA-1 fingerprint,
 * used when users configure their own Android OAuth 2.0 Client ID in Google Cloud Console.
 */
object AppSigningInfo {
    data class Details(
        val packageName: String,
        val sha1Fingerprint: String?
    )

    fun read(context: Context): Details {
        val packageName = context.packageName
        val sha1 = runCatching {
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return@runCatching null
                val signers = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES
                )
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching null

            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { byte -> "%02X".format(byte) }
        }.getOrNull()

        return Details(packageName = packageName, sha1Fingerprint = sha1)
    }
}
