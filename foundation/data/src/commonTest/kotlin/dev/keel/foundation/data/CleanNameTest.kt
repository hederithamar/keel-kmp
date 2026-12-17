package dev.keel.foundation.data

import dev.keel.foundation.data.remote.cleanName
import kotlin.test.Test
import kotlin.test.assertEquals

/** El nombre de Apple llega a veces con "+" en lugar de espacios. */
class CleanNameTest {
    @Test
    fun plusSignsAreSpaces() = assertEquals("Ana Luisa Mora", cleanName("Ana+Luisa Mora"))

    @Test
    fun extraSpacesCollapse() = assertEquals("Ana López", cleanName("  Ana   López "))
}
