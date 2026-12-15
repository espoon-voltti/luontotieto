// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto

import fi.espoo.paikkatieto.reader.IdentifiedGeometry
import fi.espoo.paikkatieto.reader.OverlappingGeometries
import fi.espoo.paikkatieto.reader.findOverlappingGeometries
import kotlin.test.Test
import kotlin.test.assertEquals
import org.locationtech.jts.io.WKTReader

class OverlappingGeometriesTest {
    private fun polygon(id: String, wkt: String) = IdentifiedGeometry(id, WKTReader().read(wkt))

    private val square = polygon("square", "POLYGON((0 0, 10 0, 10 10, 0 10, 0 0))")

    @Test
    fun `polygons apart from each other do not overlap`() {
        val distant = polygon("distant", "POLYGON((20 20, 30 20, 30 30, 20 30, 20 20))")

        assertEquals(emptyList(), findOverlappingGeometries(listOf(square, distant)))
    }

    @Test
    fun `polygons sharing only a border do not overlap`() {
        val neighbour = polygon("neighbour", "POLYGON((10 0, 20 0, 20 10, 10 10, 10 0))")

        assertEquals(emptyList(), findOverlappingGeometries(listOf(square, neighbour)))
    }

    @Test
    fun `polygons sharing only a corner do not overlap`() {
        val diagonal = polygon("diagonal", "POLYGON((10 10, 20 10, 20 20, 10 20, 10 10))")

        assertEquals(emptyList(), findOverlappingGeometries(listOf(square, diagonal)))
    }

    // Coordinates of snapped polygons can differ by their rounding error
    @Test
    fun `polygons overlapping by a rounding error do not overlap`() {
        val neighbourOverBorder =
            polygon(
                "neighbourOverBorder",
                "POLYGON((9.9999999 0, 20 0, 20 10, 9.9999999 10, 9.9999999 0))",
            )

        assertEquals(emptyList(), findOverlappingGeometries(listOf(square, neighbourOverBorder)))
    }

    @Test
    fun `polygons overlapping by a millimetre overlap`() {
        val neighbourOverBorder =
            polygon("neighbourOverBorder", "POLYGON((9.999 0, 20 0, 20 10, 9.999 10, 9.999 0))")

        assertEquals(
            listOf(OverlappingGeometries("square", "neighbourOverBorder")),
            findOverlappingGeometries(listOf(square, neighbourOverBorder)),
        )
    }

    @Test
    fun `partially covering polygons overlap`() {
        val shifted = polygon("shifted", "POLYGON((5 5, 15 5, 15 15, 5 15, 5 5))")

        assertEquals(
            listOf(OverlappingGeometries("square", "shifted")),
            findOverlappingGeometries(listOf(square, shifted)),
        )
    }

    @Test
    fun `polygon inside another overlaps`() {
        val inner = polygon("inner", "POLYGON((2 2, 4 2, 4 4, 2 4, 2 2))")

        assertEquals(
            listOf(OverlappingGeometries("square", "inner")),
            findOverlappingGeometries(listOf(square, inner)),
        )
    }

    @Test
    fun `polygon inside the hole of another does not overlap`() {
        val ring =
            polygon(
                "ring",
                "POLYGON((0 0, 10 0, 10 10, 0 10, 0 0), (2 2, 8 2, 8 8, 2 8, 2 2))",
            )
        val island = polygon("island", "POLYGON((2 2, 8 2, 8 8, 2 8, 2 2))")

        assertEquals(emptyList(), findOverlappingGeometries(listOf(ring, island)))
    }

    @Test
    fun `identical polygons overlap`() {
        val copy = polygon("copy", "POLYGON((0 0, 10 0, 10 10, 0 10, 0 0))")

        assertEquals(
            listOf(OverlappingGeometries("square", "copy")),
            findOverlappingGeometries(listOf(square, copy)),
        )
    }

    @Test
    fun `each overlapping pair is reported once in file order`() {
        val shifted = polygon("shifted", "POLYGON((5 5, 15 5, 15 15, 5 15, 5 5))")
        val distant = polygon("distant", "POLYGON((20 20, 30 20, 30 30, 20 30, 20 20))")
        val overAll = polygon("overAll", "POLYGON((-5 -5, 40 -5, 40 40, -5 40, -5 -5))")

        assertEquals(
            listOf(
                OverlappingGeometries("square", "shifted"),
                OverlappingGeometries("square", "overAll"),
                OverlappingGeometries("shifted", "overAll"),
                OverlappingGeometries("distant", "overAll"),
            ),
            findOverlappingGeometries(listOf(square, shifted, distant, overAll)),
        )
    }
}
