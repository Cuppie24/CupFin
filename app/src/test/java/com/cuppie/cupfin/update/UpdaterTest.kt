package com.cuppie.cupfin.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterTest {
    @Test fun comparesNumberByNumber() {
        assertTrue(Updater.newer("0.4.0", "0.3.1"))
        assertTrue(Updater.newer("0.10.0", "0.9.9")) // not text order
        assertTrue(Updater.newer("1.0", "0.99.99"))
        assertTrue(Updater.newer("0.4.1", "0.4"))
        assertFalse(Updater.newer("0.4.0", "0.4.0"))
        assertFalse(Updater.newer("0.4", "0.4.0"))
        assertFalse(Updater.newer("0.3.9", "0.4.0"))
    }
}
