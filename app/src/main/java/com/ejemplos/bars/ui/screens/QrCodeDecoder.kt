package com.ejemplos.bars.ui.screens

import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/** Shared ML Kit QR-only decoder used by the live camera and the device test. */
class QrCodeDecoder {
    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
    )

    fun process(image: InputImage): Task<List<Barcode>> = scanner.process(image)
    fun close() = scanner.close()
}
