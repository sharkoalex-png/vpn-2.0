package tech.sharko.vpn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tech.sharko.vpn.domain.config.Base64Codec
import tech.sharko.vpn.domain.config.PercentCodec

class CodecsTest {

    @Test
    fun `base64 round trip`() {
        val source = "aes-256-gcm:correct horse battery"
        val encoded = Base64Codec.encode(source)
        assertEquals(source, Base64Codec.decodeToString(encoded))
    }

    @Test
    fun `base64 accepts url safe alphabet and missing padding`() {
        val encoded = Base64Codec.encode("base64>>>payload??").replace("+", "-").replace("/", "_").trimEnd('=')
        assertEquals("base64>>>payload??", Base64Codec.decodeToString(encoded))
    }

    @Test
    fun `base64 rejects invalid characters`() {
        assertNull(Base64Codec.decodeToBytes("not a base64 !!"))
    }

    @Test
    fun `percent codec round trip`() {
        assertEquals("ARCHIVE NODE / 01", PercentCodec.decode(PercentCodec.encode("ARCHIVE NODE / 01")))
    }

    @Test
    fun `percent codec keeps slashes encoded`() {
        assertEquals("http%2F1.1", PercentCodec.encode("http/1.1"))
        assertEquals("http/1.1", PercentCodec.decode("http%2F1.1"))
    }
}
