// SPDX-FileCopyrightText: 2023-2026 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

package fi.espoo.paikkatieto.reader

import org.locationtech.jts.geom.Geometry
import org.locationtech.jts.index.strtree.STRtree
import org.locationtech.jts.operation.overlayng.OverlayNG
import org.locationtech.jts.operation.overlayng.OverlayNGRobust

// Polygons snapped to each other in a GIS editor can still overlap by the rounding error of
// their coordinates. An overlap this small is not a digitising mistake.
private const val LARGEST_IGNORED_OVERLAP_SQUARE_METRES = 0.0001

data class IdentifiedGeometry(val id: String, val geometry: Geometry)

data class OverlappingGeometries(val id: String, val overlappingId: String)

fun findOverlappingGeometries(geometries: List<IdentifiedGeometry>): List<OverlappingGeometries> {
    val positionsByEnvelope = STRtree()
    geometries.forEachIndexed { position, identified ->
        positionsByEnvelope.insert(identified.geometry.envelopeInternal, position)
    }

    return geometries.flatMapIndexed { position, identified ->
        positionsByEnvelope
            .query(identified.geometry.envelopeInternal)
            .map { it as Int }
            .filter { candidatePosition -> candidatePosition > position }
            .sorted()
            .map { candidatePosition -> geometries[candidatePosition] }
            .filter { candidate ->
                overlapArea(identified.geometry, candidate.geometry) >
                    LARGEST_IGNORED_OVERLAP_SQUARE_METRES
            }
            .map { overlapping -> OverlappingGeometries(identified.id, overlapping.id) }
    }
}

private fun overlapArea(geometry: Geometry, other: Geometry): Double =
    OverlayNGRobust.overlay(geometry, other, OverlayNG.INTERSECTION).area
