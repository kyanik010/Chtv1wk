package dev.novastream.core.datastore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasscodeHasherTest {

    @Test
    fun hashAndVerify_roundTripSucceedsAndRejectsWrongPin() {
        val hashed = PasscodeHasher.hash("4829")
        assertEquals(64, hashed.hashHex.length)
        assertEquals(32, hashed.saltHex.length)
        assertTrue(PasscodeHasher.verify("4829", hashed.hashHex, hashed.saltHex))
        assertFalse(PasscodeHasher.verify("4820", hashed.hashHex, hashed.saltHex))
        assertFalse(PasscodeHasher.verify("", hashed.hashHex, hashed.saltHex))
    }

    @Test
    fun hash_usesUniqueRandomSaltPerInvocation() {
        val first = PasscodeHasher.hash("1234")
        val second = PasscodeHasher.hash("1234")
        assertNotEquals(first.saltHex, second.saltHex)
        assertNotEquals(first.hashHex, second.hashHex)
    }

    @Test
    fun verify_rejectsMalformedHexInputsGracefully() {
        assertFalse(PasscodeHasher.verify("1234", "not-hex", "zz"))
        assertFalse(PasscodeHasher.verify("1234", "abc", "1234"))
    }
}
