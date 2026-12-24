package dev.fyro.dailycommit.updates

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VersionComparisonTest {
    @Test
    fun comparesEveryPartAsANumber() {
        assertTrue(isNewerVersion("v0.10.0", "0.9.0"))
        assertTrue(isNewerVersion("v0.1.2", "0.1.1"))
        assertTrue(isNewerVersion("v1.0.0", "0.99.99"))
        assertTrue(isNewerVersion("0.2.1", "0.2"))

        assertFalse(isNewerVersion("v0.9.0", "0.10.0"))
        assertFalse(isNewerVersion("v0.1.1", "0.1.1"))
        assertFalse(isNewerVersion("v0.2.0", "0.2"))
    }

    @Test
    fun ignoresWhatIsNotAPlainVersion() {
        for (version in listOf("", "v", "latest", "v0.2.0-rc.1", "0..2", "0.2.", "v99999999999")) {
            assertFalse(isNewerVersion(version, "0.1.0"), version)
            assertFalse(isNewerVersion("9.0.0", version), version)
        }
    }
}
