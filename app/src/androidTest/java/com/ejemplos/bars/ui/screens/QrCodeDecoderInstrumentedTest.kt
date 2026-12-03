package com.ejemplos.bars.ui.screens

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.google.android.gms.tasks.Tasks
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises ML Kit against a generated QR bitmap instead of only testing text entry. */
@RunWith(AndroidJUnit4::class)
class QrCodeDecoderInstrumentedTest {
    @Test fun decodesGeneratedQrImage() {
        val expected = "SCL-PLAZA-001"
        val matrix = QRCodeWriter().encode(expected, BarcodeFormat.QR_CODE, 480, 480)
        val bitmap = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                bitmap.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
        }
        val decoder = QrCodeDecoder()
        try {
            val codes = Tasks.await(decoder.process(InputImage.fromBitmap(bitmap, 0)))
            assertEquals(expected, codes.single().rawValue)
        } finally {
            decoder.close()
            bitmap.recycle()
        }
    }
}
