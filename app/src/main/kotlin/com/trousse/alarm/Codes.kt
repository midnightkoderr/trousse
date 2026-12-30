package com.trousse.alarm

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter

/** Reads QR codes and barcodes. */
class CodeReader {
    private val reader = MultiFormatReader().apply {
        setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to FORMATS, DecodeHintType.TRY_HARDER to true))
    }

    /** The content of the code in a picture, or null if there is none. [luminance] has [stride] bytes for each row. */
    fun read(luminance: ByteArray, stride: Int, width: Int, height: Int): String? {
        val source = PlanarYUVLuminanceSource(luminance, stride, height, 0, 0, width, height, false)
        return try {
            reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
        } catch (_: NotFoundException) {
            null
        } catch (_: RuntimeException) {
            // Some damaged codes make the decoder fail, which must not stop a ringing alarm
            null
        } finally {
            reader.reset()
        }
    }

    private companion object {
        /** Only formats with a checksum, because a misread code would never match again. */
        val FORMATS = listOf(
            BarcodeFormat.QR_CODE,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.AZTEC,
            BarcodeFormat.PDF_417,
            BarcodeFormat.EAN_13,
            BarcodeFormat.EAN_8,
            BarcodeFormat.UPC_A,
            BarcodeFormat.UPC_E,
            BarcodeFormat.CODE_128,
        )
    }
}

/** The dark modules of a square QR code, row by row, including the empty border that it needs. */
class QrCode(content: String) {
    private val modules = QRCodeWriter()
        .encode(content, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 4))

    val size: Int = modules.width

    fun isDark(x: Int, y: Int): Boolean = modules[x, y]
}
