package tech.sharko.vpn.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.domain.log.SecretRedactor

class SecretRedactorTest {

    private val uuid = "11111111-2222-3333-4444-555555555555"

    @Test
    fun `masks uuid`() {
        val masked = SecretRedactor.redact("node uuid=$uuid attached")
        assertFalse(masked.contains(uuid))
        assertTrue(masked.contains("***"))
    }

    @Test
    fun `masks json password field`() {
        val masked = SecretRedactor.redact("""{"password":"super-secret-value","address":"example.org"}""")
        assertFalse(masked.contains("super-secret-value"))
        assertTrue(masked.contains("example.org"))
    }

    @Test
    fun `masks link userinfo`() {
        val masked = SecretRedactor.redact("dial vless://$uuid@example.org:443?security=tls failed")
        assertFalse(masked.contains(uuid))
        assertTrue(masked.contains("vless://***@example.org:443"))
    }

    @Test
    fun `masks shadowsocks payload`() {
        val masked = SecretRedactor.redact("ss://YWVzLTI1Ni1nY206c2VjcmV0@example.org:8388")
        assertFalse(masked.contains("YWVzLTI1Ni1nY206c2VjcmV0"))
    }

    @Test
    fun `masks key value secrets`() {
        val masked = SecretRedactor.redact("token=abcdef123456 privateKey=XYZ987")
        assertFalse(masked.contains("abcdef123456"))
        assertFalse(masked.contains("XYZ987"))
    }

    @Test
    fun `keeps plain diagnostic text intact`() {
        val message = "core started on 127.0.0.1:10808 with mode=vpn"
        assertTrue(SecretRedactor.redact(message).contains("127.0.0.1:10808"))
    }
}
