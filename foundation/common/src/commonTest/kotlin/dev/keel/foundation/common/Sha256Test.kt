package dev.keel.foundation.common

import kotlin.test.Test
import kotlin.test.assertEquals

class Sha256Test {
    @Test
    fun knownVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256.hex(""))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256.hex("abc"))
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            Sha256.hex("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
    }

    @Test
    fun theKeyIgnoresCase() {
        assertEquals(emailKey("ana@keel.dev"), emailKey("Ana@Keel.dev"))
        // The same one Python (hashlib) and the rules (hashing.sha256) compute.
        assertEquals("1dfddc64c101d3f6982fcc9a10e5b56a9e346d24783c366571b7bda68f260c72", emailKey("ana@keel.dev"))
    }
}
