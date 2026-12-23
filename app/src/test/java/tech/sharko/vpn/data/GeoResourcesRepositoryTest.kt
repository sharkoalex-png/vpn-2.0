package tech.sharko.vpn.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sharko.vpn.data.repo.GeoResourcesRepository

class GeoResourcesRepositoryTest {

    @Test
    fun `downloads geo assets from published rule sets`() {
        val bases = GeoResourcesRepository.DOWNLOAD_BASES

        assertTrue(bases.size >= 2)
        assertEquals(
            "https://github.com/Loyalsoldier/v2ray-rules-dat/releases/latest/download",
            bases.first()
        )
        assertTrue(bases.all { it.startsWith("https://") })
        assertTrue(bases.none { it.contains("sharko.tech") })
    }
}
