package com.ammarishfaq.wayglance.data.vector

/**
 * Minimal Mapbox Vector Tile (MVT) reader — just enough protobuf to get layer features and
 * geometry, with no external dependencies. Geometry is normalised to 0..1 within the tile so
 * callers do not need to know the extent.
 */
object Mvt {

    enum class GeomType { UNKNOWN, POINT, LINESTRING, POLYGON }

    data class Pt(val x: Float, val y: Float)

    data class Feature(
        val id: Long,
        val type: GeomType,
        val tags: Map<String, Any?>,
        val geometry: List<List<Pt>>
    ) {
        fun tag(key: String): String? = tags[key]?.toString()
        fun tagLong(key: String): Long? = (tags[key] as? Number)?.toLong()
    }

    data class Layer(val name: String, val extent: Int, val features: List<Feature>)

    data class Tile(val layers: List<Layer>)

    fun decode(bytes: ByteArray): Tile {
        val reader = ProtoReader(bytes)
        val layers = ArrayList<Layer>()
        while (!reader.atEnd) {
            val tag = reader.readTag()
            val field = tag ushr 3
            when {
                field == 3 && tag and 7 == 2 -> layers.add(readLayer(reader.readBytes()))
                else -> reader.skip(tag and 7)
            }
        }
        return Tile(layers)
    }

    private fun readLayer(bytes: ByteArray): Layer {
        val reader = ProtoReader(bytes)
        var name = ""
        var extent = 4096
        val keys = ArrayList<String>()
        val values = ArrayList<Any?>()
        val rawFeatures = ArrayList<ByteArray>()

        while (!reader.atEnd) {
            val tag = reader.readTag()
            when (tag ushr 3) {
                1 -> name = reader.readString()
                2 -> rawFeatures.add(reader.readBytes())
                3 -> keys.add(reader.readString())
                4 -> values.add(readValue(reader.readBytes()))
                5 -> extent = reader.readVarint().toInt()
                else -> reader.skip(tag and 7)
            }
        }

        val features = rawFeatures.map { readFeature(it, keys, values, extent.toFloat()) }
        return Layer(name, extent, features)
    }

    private fun readFeature(bytes: ByteArray, keys: List<String>, values: List<Any?>, extent: Float): Feature {
        val reader = ProtoReader(bytes)
        var id = 0L
        var type = GeomType.UNKNOWN
        var tagInts: IntArray = IntArray(0)
        var geometryInts: IntArray = IntArray(0)

        while (!reader.atEnd) {
            val tag = reader.readTag()
            when (tag ushr 3) {
                1 -> id = reader.readVarint()
                2 -> tagInts = reader.readPackedVarints()
                3 -> type = when (reader.readVarint().toInt()) {
                    1 -> GeomType.POINT
                    2 -> GeomType.LINESTRING
                    3 -> GeomType.POLYGON
                    else -> GeomType.UNKNOWN
                }
                4 -> geometryInts = reader.readPackedVarints()
                else -> reader.skip(tag and 7)
            }
        }

        val tags = HashMap<String, Any?>()
        var i = 0
        while (i + 1 < tagInts.size) {
            val key = keys.getOrNull(tagInts[i])
            val value = values.getOrNull(tagInts[i + 1])
            if (key != null) tags[key] = value
            i += 2
        }

        return Feature(id, type, tags, decodeGeometry(geometryInts, type, extent))
    }

    private fun readValue(bytes: ByteArray): Any? {
        val reader = ProtoReader(bytes)
        while (!reader.atEnd) {
            val tag = reader.readTag()
            when (tag ushr 3) {
                1 -> return reader.readString()
                2 -> return reader.readFloat()
                3 -> return reader.readDouble()
                4, 5 -> return reader.readVarint()
                6 -> return zigZag(reader.readVarint())
                7 -> return reader.readVarint() != 0L
                else -> reader.skip(tag and 7)
            }
        }
        return null
    }

    /**
     * MVT geometry is a packed command stream: command integer = (count << 3) | id, where
     * id 1=MoveTo, 2=LineTo, 7=ClosePath, followed by zig-zag encoded deltas.
     */
    private fun decodeGeometry(commands: IntArray, type: GeomType, extent: Float): List<List<Pt>> {
        val paths = ArrayList<List<Pt>>()
        var current = ArrayList<Pt>()
        var x = 0L
        var y = 0L
        var i = 0

        fun emit() {
            if (current.size > 1) paths.add(current)
            current = ArrayList()
        }

        while (i < commands.size) {
            val command = commands[i++]
            val id = command and 7
            val count = command ushr 3
            when (id) {
                1, 2 -> {
                    if (id == 1) emit()
                    var n = 0
                    while (n < count) {
                        if (i + 1 >= commands.size) break
                        x += zigZag(commands[i++].toLong())
                        y += zigZag(commands[i++].toLong())
                        current.add(Pt(x / extent, y / extent))
                        n++
                    }
                }
                7 -> emit()
                else -> return paths
            }
        }
        emit()
        return paths
    }

    private fun zigZag(value: Long): Long = (value shr 1) xor -(value and 1L)

    /** Cursor-based protobuf primitive reader. */
    private class ProtoReader(private val buf: ByteArray, private var pos: Int = 0) {
        val atEnd: Boolean get() = pos >= buf.size

        fun readTag(): Int = readVarint().toInt()

        fun readVarint(): Long {
            var result = 0L
            var shift = 0
            while (pos < buf.size) {
                val b = buf[pos++].toInt() and 0xFF
                result = result or ((b and 0x7F).toLong() shl shift)
                if (b and 0x80 == 0) break
                shift += 7
                if (shift > 63) break
            }
            return result
        }

        fun readBytes(): ByteArray {
            val length = readVarint().toInt()
            val end = (pos + length).coerceAtMost(buf.size)
            val out = buf.copyOfRange(pos, end)
            pos = end
            return out
        }

        fun readString(): String = String(readBytes(), Charsets.UTF_8)

        fun readFloat(): Float = Float.fromBits(readFixed(4).toInt())

        fun readDouble(): Double = Double.fromBits(readFixed(8))

        fun readPackedVarints(): IntArray {
            val bytes = readBytes()
            val reader = ProtoReader(bytes)
            val out = ArrayList<Int>()
            while (!reader.atEnd) out.add(reader.readVarint().toInt())
            return out.toIntArray()
        }

        private fun readFixed(count: Int): Long {
            var value = 0L
            for (i in 0 until count) {
                val b = if (pos < buf.size) buf[pos++].toInt() and 0xFF else 0
                value = value or (b.toLong() shl (8 * i))
            }
            return value
        }

        fun skip(wireType: Int) {
            when (wireType) {
                0 -> readVarint()
                1 -> pos += 8
                2 -> pos += readVarint().toInt()
                5 -> pos += 4
                else -> pos = buf.size
            }
        }
    }
}
