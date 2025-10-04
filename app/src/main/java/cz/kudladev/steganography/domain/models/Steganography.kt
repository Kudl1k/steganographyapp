package cz.kudladev.steganography.domain.models

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import kotlin.and
import kotlin.collections.get
import kotlin.div
import kotlin.experimental.xor
import kotlin.or
import kotlin.rem
import kotlin.shl
import kotlin.shr
import kotlin.text.compareTo
import kotlin.text.toByte
import kotlin.times

class Steganography(
    val image: ImageInfo,
) {

    val everyPixel = EveryPixel(image)
    val everyEvenPixel = EveryEvenPixel(image)
    val everyOddPixel = EveryOddPixel(image)
    val everyPixelOnEdge = EveryPixelOnEdge(image)

    // Payload sizes in bits
    companion object{
        const val FILE_TYPE = 1 // 0 = file, 1 = text
        const val ALGORITHM_TYPE = 8 // 0 = every pixel, 1 = every even pixel, 2 = every odd pixel, 3 every pixel on edge
        const val FILE_NAME = 64 * 8 // max 64 characters for file name
        const val START_POSITION_SIZE = 32 // bits to store start position
        const val END_POSITION_SIZE = 32 // bits to store end position
        const val PAYLOAD_SIZE = FILE_TYPE + ALGORITHM_TYPE + FILE_NAME + START_POSITION_SIZE + END_POSITION_SIZE

        fun ByteArray.toStringUtf8(): String = String(this, Charsets.UTF_8)

    }


    sealed class FileType(val value: Int) {
        object TEXT : FileType(0)
        object FILE : FileType(1)
        companion object {
            fun fromInt(value: Int): FileType? = when (value) {
                0 -> TEXT
                1 -> FILE
                else -> null
            }
        }
    }

    interface AlgorithmType {
        val emptySpace: Long
        val emptySpaceInChars: Long
            get() = emptySpace / 8
        val bitmap: Bitmap
        fun canFitData(dataSize: Long): Boolean = dataSize <= emptySpace
        fun hideBits(text: String? = null, file: Info? = null, password: String? = null): Bitmap
        fun readBits(password: String? = null): Pair<String, ByteArray>

        fun encryptPayload(payload: ByteArray, password: String): ByteArray {
            // Simple XOR encryption for demonstration purposes
            val encrypted = ByteArray(payload.size)
            for (i in payload.indices) {
                val char = payload[i]
                val keyChar = password[i % password.length].code.toByte()
                encrypted[i] = char.xor(keyChar)
            }
            return encrypted
        }

        fun decryptPayload(payload: ByteArray, password: String): ByteArray {
            // Simple XOR decryption (same as encryption)
            return encryptPayload(payload, password)
        }
    }

    class EveryPixel(private val image: ImageInfo) : Steganography.AlgorithmType {

        companion object{
            const val VALUE = 0
        }

        override val emptySpace: Long = (image.width * image.height * 3) - PAYLOAD_SIZE
        override val bitmap: Bitmap = image.bitmap

        override fun hideBits(text: String?, file: Info?, password: String?): Bitmap {
            val payloadBytes = when {
                file != null -> file.data
                text != null -> text.toByteArray(Charsets.UTF_8)
                else -> ByteArray(0)
            }

            val finalPayload = if (!password.isNullOrEmpty()) encryptPayload(payloadBytes, password) else payloadBytes

            val payloadBits = finalPayload.flatMap { byte ->
                (7 downTo 0).map { bit -> ((byte.toInt() shr bit) and 1) }
            }

            val metaBits = mutableListOf<Int>()

            // 1 bit file type
            metaBits.add(if (file == null) 1 else 0)

            // 8 bits algorithm id
            metaBits.addAll((7 downTo 0).map { (VALUE shr it) and 1 })

            // 512 bits (64 bytes) file name
            val fileName = (file?.name ?: "").padEnd(64, '\u0000').take(64)
            val fileNameBytes = fileName.toByteArray(Charsets.UTF_8)
            fileNameBytes.forEach { byte ->
                metaBits.addAll((7 downTo 0).map { (byte.toInt() shr it) and 1 })
            }

            // Start/end positions (bit indices in the full bit stream)
            val startPosition = PAYLOAD_SIZE
            val endPosition = startPosition + payloadBits.size - 1

            // 32 bits start
            metaBits.addAll((31 downTo 0).map { (startPosition shr it) and 1 })
            // 32 bits end
            metaBits.addAll((31 downTo 0).map { (endPosition shr it) and 1 })

            val allBits = metaBits + payloadBits

            val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            var bitIndex = 0
            outer@ for (y in 0 until mutableBitmap.height) {
                for (x in 0 until mutableBitmap.width) {
                    var pixel = mutableBitmap.getPixel(x, y)
                    var r = (pixel shr 16) and 0xFF
                    var g = (pixel shr 8) and 0xFF
                    var b = pixel and 0xFF

                    if (bitIndex < allBits.size) r = (r and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) g = (g and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) b = (b and 0xFE) or allBits[bitIndex++]

                    val newPixel = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    mutableBitmap.setPixel(x, y, newPixel)

                    if (bitIndex >= allBits.size) break@outer
                }
            }
            return mutableBitmap
        }

        override fun readBits(password: String?): Pair<String, ByteArray> {
            val bits = ArrayList<Int>(bitmap.width * bitmap.height * 3)
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    val pixel = bitmap.getPixel(x, y)
                    bits.add((pixel shr 16) and 1)
                    bits.add((pixel shr 8) and 1)
                    bits.add(pixel and 1)
                }
            }

            var idx = 0

            // 1 bit file type (unused here but parsed)
            val fileType = bits[idx++]

            // 8 bits algorithm id
            val algorithmType = bits.subList(idx, idx + 8).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 8

            // 64 bytes filename
            val fileNameBytes = ByteArray(64)
            repeat(64) { i ->
                fileNameBytes[i] = bits.subList(idx, idx + 8).fold(0) { acc, b -> (acc shl 1) or b }.toByte()
                idx += 8
            }
            val fileName = String(fileNameBytes).trimEnd('\u0000')

            // 32 bits start
            val startPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32
            // 32 bits end
            val endPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32

            // Validate
            if (startPosition < PAYLOAD_SIZE || endPosition < startPosition || endPosition >= bits.size) {
                return Pair(fileName, ByteArray(0))
            }

            val payloadBitCount = endPosition - startPosition + 1
            val payloadBits = bits.subList(startPosition, endPosition + 1)

            val payloadBytes = ByteArray(payloadBitCount / 8)
            for (i in payloadBytes.indices) {
                payloadBytes[i] = payloadBits.subList(i * 8, (i + 1) * 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
            }

            val finalPayload = if (!password.isNullOrEmpty()) decryptPayload(payloadBytes, password) else payloadBytes
            return Pair(fileName, finalPayload)
        }
    }





    class EveryEvenPixel(private val image: ImageInfo) : AlgorithmType {
        companion object {
            const val VALUE = 1
        }

        override val emptySpace: Long =
            ((image.width * image.height * 3L) / 2) - PAYLOAD_SIZE
        override val bitmap: Bitmap = image.bitmap

        override fun hideBits(text: String?, file: Info?, password: String?): Bitmap {
            val payloadBytes = when {
                file != null -> file.data
                text != null -> text.toByteArray(Charsets.UTF_8)
                else -> ByteArray(0)
            }

            val finalPayload =
                if (!password.isNullOrEmpty()) encryptPayload(payloadBytes, password) else payloadBytes

            val payloadBits = finalPayload.flatMap { byte ->
                (7 downTo 0).map { bit -> (byte.toInt() shr bit) and 1 }
            }

            val metaBits = mutableListOf<Int>()

            // 1 bit file type (1 = text, 0 = file per existing convention)
            metaBits.add(if (file == null) 1 else 0)

            // 8 bits algorithm id
            metaBits.addAll((7 downTo 0).map { (VALUE shr it) and 1 })

            // 64 bytes filename (padded)
            val fileName = (file?.name ?: "").padEnd(64, '\u0000').take(64)
            fileName.toByteArray(Charsets.UTF_8).forEach { b ->
                metaBits.addAll((7 downTo 0).map { (b.toInt() shr it) and 1 })
            }

            // Start/end (bit indices inside concatenated stream)
            val startPosition = PAYLOAD_SIZE
            val endPosition = startPosition + payloadBits.size - 1
            metaBits.addAll((31 downTo 0).map { (startPosition shr it) and 1 })
            metaBits.addAll((31 downTo 0).map { (endPosition shr it) and 1 })

            val allBits = metaBits + payloadBits

            val mutable = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            var bitIndex = 0
            val width = mutable.width

            outer@ for (y in 0 until mutable.height) {
                for (x in 0 until width) {
                    val linear = y * width + x
                    if (linear % 2 != 0) continue // only even pixels

                    var pixel = mutable.getPixel(x, y)
                    var r = (pixel shr 16) and 0xFF
                    var g = (pixel shr 8) and 0xFF
                    var b = pixel and 0xFF

                    if (bitIndex < allBits.size) r = (r and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) g = (g and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) b = (b and 0xFE) or allBits[bitIndex++]

                    pixel = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    mutable.setPixel(x, y, pixel)

                    if (bitIndex >= allBits.size) break@outer
                }
            }
            return mutable
        }

        override fun readBits(password: String?): Pair<String, ByteArray> {
            val bits = ArrayList<Int>((bitmap.width * bitmap.height * 3) / 2)
            val width = bitmap.width

            for (y in 0 until bitmap.height) {
                for (x in 0 until width) {
                    val linear = y * width + x
                    if (linear % 2 != 0) continue
                    val pixel = bitmap.getPixel(x, y)
                    bits.add((pixel shr 16) and 1)
                    bits.add((pixel shr 8) and 1)
                    bits.add(pixel and 1)
                }
            }

            var idx = 0

            // 1 bit file type
            val fileType = bits[idx++]

            // 8 bits algorithm id
            val algorithmType = bits.subList(idx, idx + 8).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 8

            // 64 bytes filename
            val fileNameBytes = ByteArray(64)
            repeat(64) { i ->
                fileNameBytes[i] = bits.subList(idx, idx + 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
                idx += 8
            }
            val fileName = String(fileNameBytes).trimEnd('\u0000')

            // 32 bits start
            val startPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32
            // 32 bits end
            val endPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32

            if (startPosition < PAYLOAD_SIZE || endPosition < startPosition || endPosition >= bits.size) {
                return fileName to ByteArray(0)
            }

            val payloadBits = bits.subList(startPosition, endPosition + 1)
            val payloadBytes = ByteArray(payloadBits.size / 8)
            for (i in payloadBytes.indices) {
                payloadBytes[i] = payloadBits.subList(i * 8, (i + 1) * 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
            }

            val finalPayload =
                if (!password.isNullOrEmpty()) decryptPayload(payloadBytes, password) else payloadBytes

            return fileName to finalPayload
        }
    }


    class EveryOddPixel(private val image: ImageInfo) : Steganography.AlgorithmType {
        companion object {
            const val VALUE = 2
        }

        override val emptySpace: Long = ((image.width * image.height * 3L) / 2) - Steganography.PAYLOAD_SIZE
        override val bitmap: Bitmap = image.bitmap

        override fun hideBits(text: String?, file: Info?, password: String?): Bitmap {
            val payloadBytes = when {
                file != null -> file.data
                text != null -> text.toByteArray(Charsets.UTF_8)
                else -> ByteArray(0)
            }
            val finalPayload = if (!password.isNullOrEmpty()) encryptPayload(payloadBytes, password) else payloadBytes

            val payloadBits = finalPayload.flatMap { byte ->
                (7 downTo 0).map { bit -> (byte.toInt() shr bit) and 1 }
            }

            val metaBits = mutableListOf<Int>()
            // 1 bit file type (1 = text, 0 = file)
            metaBits.add(if (file == null) 1 else 0)
            // 8 bits algorithm id
            metaBits.addAll((7 downTo 0).map { (VALUE shr it) and 1 })
            // 64 bytes file name
            val fileName = (file?.name ?: "").padEnd(64, '\u0000').take(64)
            fileName.toByteArray(Charsets.UTF_8).forEach { b ->
                metaBits.addAll((7 downTo 0).map { (b.toInt() shr it) and 1 })
            }
            // start / end positions
            val startPosition = Steganography.PAYLOAD_SIZE
            val endPosition = startPosition + payloadBits.size - 1
            metaBits.addAll((31 downTo 0).map { (startPosition shr it) and 1 })
            metaBits.addAll((31 downTo 0).map { (endPosition shr it) and 1 })

            val allBits = metaBits + payloadBits

            // Capacity check (approx)
            val totalPixels = bitmap.width * bitmap.height
            val usablePixels = totalPixels / 2
            val capacityBits = usablePixels * 3
            if (allBits.size > capacityBits) {
                throw IllegalArgumentException("Payload too large for EveryOddPixel")
            }

            val mutable = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            var bitIndex = 0
            val width = mutable.width

            outer@ for (y in 0 until mutable.height) {
                for (x in 0 until width) {
                    val linear = y * width + x
                    if (linear % 2 == 0) continue // only odd pixels
                    var pixel = mutable.getPixel(x, y)
                    var r = (pixel shr 16) and 0xFF
                    var g = (pixel shr 8) and 0xFF
                    var b = pixel and 0xFF

                    if (bitIndex < allBits.size) r = (r and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) g = (g and 0xFE) or allBits[bitIndex++]
                    if (bitIndex < allBits.size) b = (b and 0xFE) or allBits[bitIndex++]

                    pixel = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    mutable.setPixel(x, y, pixel)

                    if (bitIndex >= allBits.size) break@outer
                }
            }
            return mutable
        }

        override fun readBits(password: String?): Pair<String, ByteArray> {
            val bits = ArrayList<Int>((bitmap.width * bitmap.height * 3) / 2)
            val width = bitmap.width
            for (y in 0 until bitmap.height) {
                for (x in 0 until width) {
                    val linear = y * width + x
                    if (linear % 2 == 0) continue
                    val pixel = bitmap.getPixel(x, y)
                    bits.add((pixel shr 16) and 1)
                    bits.add((pixel shr 8) and 1)
                    bits.add(pixel and 1)
                }
            }

            var idx = 0
            val fileType = bits[idx++] // 1 bit
            val algorithmType = bits.subList(idx, idx + 8).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 8

            val fileNameBytes = ByteArray(64)
            repeat(64) { i ->
                fileNameBytes[i] = bits.subList(idx, idx + 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
                idx += 8
            }
            val fileName = String(fileNameBytes).trimEnd('\u0000')

            val startPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32
            val endPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32

            if (startPosition < Steganography.PAYLOAD_SIZE || endPosition < startPosition || endPosition >= bits.size) {
                return fileName to ByteArray(0)
            }

            val payloadBits = bits.subList(startPosition, endPosition + 1)
            val payloadBytes = ByteArray(payloadBits.size / 8)
            for (i in payloadBytes.indices) {
                payloadBytes[i] = payloadBits.subList(i * 8, (i + 1) * 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
            }

            val finalPayload =
                if (!password.isNullOrEmpty()) decryptPayload(payloadBytes, password) else payloadBytes

            return fileName to finalPayload
        }
    }


    class EveryPixelOnEdge(private val image: ImageInfo) : Steganography.AlgorithmType {
        companion object {
            const val VALUE = 3
        }

        // Approximation kept consistent with prior formula (corners counted twice in estimate).
        override val emptySpace: Long = (2L * (image.width + image.height) * 3) - Steganography.PAYLOAD_SIZE
        override val bitmap: Bitmap = image.bitmap

        private fun edgeCoordinates(w: Int, h: Int): List<Pair<Int, Int>> {
            val coords = ArrayList<Pair<Int, Int>>(2 * (w + h))
            if (w == 0 || h == 0) return coords
            // Top row
            for (x in 0 until w) coords.add(x to 0)
            // Right column (excluding corners)
            for (y in 1 until h - 1) coords.add((w - 1) to y)
            if (h > 1) {
                // Bottom row
                for (x in w - 1 downTo 0) coords.add(x to (h - 1))
            }
            // Left column (excluding corners)
            for (y in h - 2 downTo 1) coords.add(0 to y)
            return coords
        }

        override fun hideBits(text: String?, file: Info?, password: String?): Bitmap {
            val payloadBytes = when {
                file != null -> file.data
                text != null -> text.toByteArray(Charsets.UTF_8)
                else -> ByteArray(0)
            }
            val finalPayload = if (!password.isNullOrEmpty()) encryptPayload(payloadBytes, password) else payloadBytes

            val payloadBits = finalPayload.flatMap { b ->
                (7 downTo 0).map { bit -> (b.toInt() shr bit) and 1 }
            }

            val metaBits = mutableListOf<Int>()
            // 1 bit file type (1=text, 0=file)
            metaBits.add(if (file == null) 1 else 0)
            // 8 bits algorithm id
            metaBits.addAll((7 downTo 0).map { (VALUE shr it) and 1 })
            // 64 bytes filename (padded)
            val fileName = (file?.name ?: "").padEnd(64, '\u0000').take(64)
            fileName.toByteArray(Charsets.UTF_8).forEach { byte ->
                metaBits.addAll((7 downTo 0).map { (byte.toInt() shr it) and 1 })
            }
            // Start / end positions
            val startPosition = Steganography.PAYLOAD_SIZE
            val endPosition = startPosition + payloadBits.size - 1
            metaBits.addAll((31 downTo 0).map { (startPosition shr it) and 1 })
            metaBits.addAll((31 downTo 0).map { (endPosition shr it) and 1 })

            val allBits = metaBits + payloadBits

            val coords = edgeCoordinates(bitmap.width, bitmap.height)
            val capacityBits = coords.size * 3
            if (allBits.size > capacityBits) {
                throw IllegalArgumentException("Payload too large for EveryPixelOnEdge (needs ${allBits.size}, has $capacityBits bits)")
            }

            val mutable = bitmap.copy(Bitmap.Config.ARGB_8888, true)
            var bitIndex = 0

            outer@ for ((x, y) in coords) {
                var pixel = mutable.getPixel(x, y)
                var r = (pixel shr 16) and 0xFF
                var g = (pixel shr 8) and 0xFF
                var b = pixel and 0xFF

                if (bitIndex < allBits.size) r = (r and 0xFE) or allBits[bitIndex++]
                if (bitIndex < allBits.size) g = (g and 0xFE) or allBits[bitIndex++]
                if (bitIndex < allBits.size) b = (b and 0xFE) or allBits[bitIndex++]

                pixel = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                mutable.setPixel(x, y, pixel)

                if (bitIndex >= allBits.size) break@outer
            }
            return mutable
        }

        override fun readBits(password: String?): Pair<String, ByteArray> {
            val coords = edgeCoordinates(bitmap.width, bitmap.height)
            val bits = ArrayList<Int>(coords.size * 3)
            for ((x, y) in coords) {
                val p = bitmap.getPixel(x, y)
                bits.add((p shr 16) and 1)
                bits.add((p shr 8) and 1)
                bits.add(p and 1)
            }

            var idx = 0
            if (bits.size < Steganography.PAYLOAD_SIZE) return "" to ByteArray(0)

            // 1 bit file type
            val fileType = bits[idx++]

            // 8 bits algorithm id
            val algorithmType = bits.subList(idx, idx + 8).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 8

            // 64 bytes filename
            val fileNameBytes = ByteArray(64)
            repeat(64) { i ->
                fileNameBytes[i] = bits.subList(idx, idx + 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
                idx += 8
            }
            val fileName = String(fileNameBytes).trimEnd('\u0000')

            // 32 bits start
            val startPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32
            // 32 bits end
            val endPosition = bits.subList(idx, idx + 32).fold(0) { acc, b -> (acc shl 1) or b }
            idx += 32

            if (startPosition < Steganography.PAYLOAD_SIZE || endPosition < startPosition || endPosition >= bits.size) {
                return fileName to ByteArray(0)
            }

            val payloadBits = bits.subList(startPosition, endPosition + 1)
            val payloadBytes = ByteArray(payloadBits.size / 8)
            for (i in payloadBytes.indices) {
                payloadBytes[i] = payloadBits.subList(i * 8, (i + 1) * 8)
                    .fold(0) { acc, b -> (acc shl 1) or b }.toByte()
            }

            val finalPayload =
                if (!password.isNullOrEmpty()) decryptPayload(payloadBytes, password) else payloadBytes

            return fileName to finalPayload
        }
    }


    fun getAlgorithmByType(type: Int): AlgorithmType? = when (type) {
        0 -> everyPixel
        1 -> everyEvenPixel
        2 -> everyOddPixel
        3 -> everyPixelOnEdge
        else -> null
    }

    fun detectAlgorithmType(bitmap: Bitmap): Int {
        // We need at least 9 bits (1 file type + 8 algorithm id)
        fun extractBitsEveryPixel(): List<Int> {
            val bits = ArrayList<Int>(9)
            loop@ for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    val p = bitmap.getPixel(x, y)
                    bits.add((p shr 16) and 1)
                    if (bits.size == 9) break@loop
                    bits.add((p shr 8) and 1)
                    if (bits.size == 9) break@loop
                    bits.add(p and 1)
                    if (bits.size == 9) break@loop
                }
            }
            return bits
        }

        fun extractBitsEveryEven(): List<Int> {
            val bits = ArrayList<Int>(9)
            val w = bitmap.width
            loop@ for (y in 0 until bitmap.height) {
                for (x in 0 until w) {
                    val linear = y * w + x
                    if (linear % 2 != 0) continue
                    val p = bitmap.getPixel(x, y)
                    bits.add((p shr 16) and 1)
                    if (bits.size == 9) break@loop
                    bits.add((p shr 8) and 1)
                    if (bits.size == 9) break@loop
                    bits.add(p and 1)
                    if (bits.size == 9) break@loop
                }
            }
            return bits
        }

        fun extractBitsEveryOdd(): List<Int> {
            val bits = ArrayList<Int>(9)
            val w = bitmap.width
            loop@ for (y in 0 until bitmap.height) {
                for (x in 0 until w) {
                    val linear = y * w + x
                    if (linear % 2 == 0) continue
                    val p = bitmap.getPixel(x, y)
                    bits.add((p shr 16) and 1)
                    if (bits.size == 9) break@loop
                    bits.add((p shr 8) and 1)
                    if (bits.size == 9) break@loop
                    bits.add(p and 1)
                    if (bits.size == 9) break@loop
                }
            }
            return bits
        }

        fun edgeCoordinates(w: Int, h: Int): Sequence<Pair<Int, Int>> = sequence {
            if (w == 0 || h == 0) return@sequence
            for (x in 0 until w) yield(Pair(x, 0))                 // top
            for (y in 1 until h - 1) yield(Pair(w - 1, y))         // right
            if (h > 1) for (x in w - 1 downTo 0) yield(Pair(x, h - 1)) // bottom
            for (y in h - 2 downTo 1) yield(Pair(0, y))            // left
        }

        fun extractBitsEdge(): List<Int> {
            val bits = ArrayList<Int>(9)
            for ((x, y) in edgeCoordinates(bitmap.width, bitmap.height)) {
                val p = bitmap.getPixel(x, y)
                bits.add((p shr 16) and 1)
                if (bits.size == 9) break
                bits.add((p shr 8) and 1)
                if (bits.size == 9) break
                bits.add(p and 1)
                if (bits.size == 9) break
            }
            return bits
        }

        data class Candidate(val id: Int, val bits: List<Int>)
        val candidates = listOf(
            Candidate(0, extractBitsEveryPixel()),
            Candidate(1, extractBitsEveryEven()),
            Candidate(2, extractBitsEveryOdd()),
            Candidate(3, extractBitsEdge())
        )

        for (c in candidates) {
            if (c.bits.size < 9) continue
            val algId = c.bits.subList(1, 9).fold(0) { acc, b -> (acc shl 1) or b }
            if (algId == c.id) return algId
        }
        return -1 // unknown / not found
    }


    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let {
            resolver.openOutputStream(it)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            return true
        }
        return false
    }

}