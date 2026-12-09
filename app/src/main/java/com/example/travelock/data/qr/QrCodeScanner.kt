package com.example.travelock.data.qr

import android.content.Context
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

sealed interface QrScanResult {
    data class Code(val text: String) : QrScanResult
    data object Cancelled : QrScanResult
    data object InvalidCode : QrScanResult
    data object Unavailable : QrScanResult
}

fun interface QrCodeScanner {
    suspend fun scan(): QrScanResult
}

class GoogleQrCodeScanner(context: Context) : QrCodeScanner {
    private val moduleInstall = ModuleInstall.getClient(context)
    private val client = GmsBarcodeScanning.getClient(
        context,
        GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build(),
    )

    override suspend fun scan(): QrScanResult = suspendCancellableCoroutine { continuation ->
        if (!continuation.isActive) return@suspendCancellableCoroutine
        fun finish(result: QrScanResult) {
            if (continuation.isActive) continuation.resume(result)
        }

        // The external scanner cannot be cancelled through this SDK. Ignore its
        // result if the calling screen was removed or its coroutine was cancelled.
        fun startScan() {
            try {
                client.startScan()
                    .addOnSuccessListener { barcode ->
                        val text = barcode.rawValue
                        // Keep the exact value for server-side QR validation.
                        finish(
                            if (barcode.format == Barcode.FORMAT_QR_CODE && !text.isNullOrBlank()) {
                                QrScanResult.Code(text)
                            } else {
                                QrScanResult.InvalidCode
                            },
                        )
                    }
                    .addOnCanceledListener { finish(QrScanResult.Cancelled) }
                    .addOnFailureListener { finish(QrScanResult.Unavailable) }
            } catch (_: Exception) {
                finish(QrScanResult.Unavailable)
            }
        }

        // Builds installed outside the Play Store may not get the scanner module
        // preloaded, so ask Google Play services for it before the first scan.
        try {
            moduleInstall.areModulesAvailable(client)
                .addOnSuccessListener { availability ->
                    if (availability.areModulesAvailable()) {
                        startScan()
                    } else {
                        val listener = InstallStatusListener { update ->
                            when (update.installState) {
                                InstallState.STATE_COMPLETED -> startScan()
                                InstallState.STATE_FAILED,
                                InstallState.STATE_CANCELED -> finish(QrScanResult.Unavailable)
                                else -> Unit
                            }
                        }
                        moduleInstall.installModules(
                            ModuleInstallRequest.newBuilder().addApi(client).setListener(listener).build(),
                        )
                            .addOnSuccessListener { response ->
                                if (response.areModulesAlreadyInstalled()) startScan()
                            }
                            .addOnFailureListener { finish(QrScanResult.Unavailable) }
                    }
                }
                .addOnFailureListener { startScan() }
        } catch (_: Exception) {
            startScan()
        }
    }
}
