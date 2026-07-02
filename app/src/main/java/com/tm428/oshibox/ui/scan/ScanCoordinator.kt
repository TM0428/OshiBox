package com.tm428.oshibox.ui.scan

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * GMS code scanner のラッパー。カメラ権限不要・スキャンUI込み。
 * Google Play services が必要（GMSなしエミュレータでは動かない）。
 */
class ScanCoordinator(context: Context) {

    private val scanner = GmsBarcodeScanning.getClient(
        context.applicationContext,
        GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13)
            .build(),
    )

    /** @return 読み取った生の値（EAN-13の13桁）。ユーザーキャンセル時は null */
    suspend fun scan(): String? = suspendCancellableCoroutine { cont ->
        scanner.startScan()
            .addOnSuccessListener { barcode -> cont.resume(barcode.rawValue) }
            .addOnCanceledListener { cont.resume(null) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }
}
