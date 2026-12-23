package tech.sharko.vpn.domain.config

object Base64Codec {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val reverse = IntArray(128) { -1 }.also { table ->
        ALPHABET.forEachIndexed { index, char -> table[char.code] = index }
        table['-'.code] = 62
        table['_'.code] = 63
    }

    fun encode(bytes: ByteArray): String {
        val builder = StringBuilder((bytes.size + 2) / 3 * 4)
        var index = 0
        while (index < bytes.size) {
            val b0 = bytes[index].toInt() and 0xFF
            val b1 = if (index + 1 < bytes.size) bytes[index + 1].toInt() and 0xFF else 0
            val b2 = if (index + 2 < bytes.size) bytes[index + 2].toInt() and 0xFF else 0
            builder.append(ALPHABET[b0 shr 2])
            builder.append(ALPHABET[((b0 and 0x03) shl 4) or (b1 shr 4)])
            if (index + 1 < bytes.size) builder.append(ALPHABET[((b1 and 0x0F) shl 2) or (b2 shr 6)]) else builder.append('=')
            if (index + 2 < bytes.size) builder.append(ALPHABET[b2 and 0x3F]) else builder.append('=')
            index += 3
        }
        return builder.toString()
    }

    fun encode(text: String): String = encode(text.toByteArray(Charsets.UTF_8))

    fun decodeToBytes(input: String): ByteArray? {
        val cleaned = input.trim().replace("\n", "").replace("\r", "").trimEnd('=')
        if (cleaned.isEmpty()) return null
        val output = ByteArray(cleaned.length * 3 / 4 + 3)
        var buffer = 0
        var bits = 0
        var position = 0
        for (char in cleaned) {
            val value = if (char.code < 128) reverse[char.code] else -1
            if (value < 0) return null
            buffer = (buffer shl 6) or value
            bits += 6
            if (bits >= 8) {
                bits -= 8
                output[position++] = ((buffer shr bits) and 0xFF).toByte()
            }
        }
        return output.copyOf(position)
    }

    fun decodeToString(input: String): String? =
        decodeToBytes(input)?.toString(Charsets.UTF_8)
}

object PercentCodec {
    fun decode(value: String): String {
        if (!value.contains('%')) return value
        val bytes = ArrayList<Byte>(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '%' && index + 2 < value.length) {
                val code = value.substring(index + 1, index + 3).toIntOrNull(16)
                if (code != null) {
                    bytes.add(code.toByte())
                    index += 3
                    continue
                }
            }
            if (char == '+') {
                bytes.add(' '.code.toByte())
            } else {
                bytes.addAll(char.toString().toByteArray(Charsets.UTF_8).toList())
            }
            index++
        }
        return bytes.toByteArray().toString(Charsets.UTF_8)
    }

    fun encode(value: String): String {
        val builder = StringBuilder(value.length)
        for (byte in value.toByteArray(Charsets.UTF_8)) {
            val char = byte.toInt().toChar()
            if (char.isLetterOrDigit() && byte.toInt() in 0..127 || char in "-_.~") {
                builder.append(char)
            } else {
                builder.append('%').append("%02X".format(byte.toInt() and 0xFF))
            }
        }
        return builder.toString()
    }
}
