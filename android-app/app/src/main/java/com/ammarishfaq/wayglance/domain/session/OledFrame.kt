package com.ammarishfaq.wayglance.domain.session

/** A frame ready for the panel: either 1-bit mono or 4-bit greyscale, at the panel's own size. */
data class OledFrame(
    val bytes: ByteArray,
    val grey: Boolean,
    val width: Int,
    val height: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OledFrame) return false
        return grey == other.grey && width == other.width && height == other.height &&
            bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + grey.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        return result
    }
}
