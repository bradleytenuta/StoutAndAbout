package com.bradleytenuta.stoutandabout.geofencing

import com.bradleytenuta.stoutandabout.domain.Pub
import com.bradleytenuta.stoutandabout.util.toJts
import com.bradleytenuta.stoutandabout.util.toMapbox
import com.mapbox.geojson.Feature
import com.mapbox.geojson.LineString
import com.mapbox.geojson.MultiPolygon
import com.mapbox.geojson.Point
import com.mapbox.geojson.Polygon
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.Geometry as JtsGeometry
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.index.strtree.STRtree

/**
 * Precomputed, spatially indexed representation of a [Pub] shared between map rendering
 * (`PubPolygonsEffect`) and instant GPS visit detection (`LocationVisitEffect`).
 */
data class IndexedPub(
    val key: String,
    val pub: Pub,
    val bufferedJts: JtsGeometry,
    val bufferedFeature: Feature,
    val centroid: Point?,
    internal val orderIndex: Int
)

/**
 * Immutable JTS [STRtree] spatial index built once off the main thread from buffered pub zones.
 */
class SpatialPubIndex private constructor(
    val indexedPubs: List<IndexedPub>,
    val displayFeatures: List<Feature>,
    private val strTree: STRtree,
    private val geometryFactory: GeometryFactory
) {
    val size: Int
        get() = indexedPubs.size

    fun isEmpty(): Boolean = indexedPubs.isEmpty()

    /**
     * Returns all [IndexedPub]s whose buffered zone contains (or covers) the given GPS coordinate.
     * Supports overlapping pub zones by returning every matching pub in deterministic order.
     */
    fun queryIndexedContaining(longitude: Double, latitude: Double): List<IndexedPub> {
        if (indexedPubs.isEmpty()) return emptyList()

        val userPoint = geometryFactory.createPoint(Coordinate(longitude, latitude))
        @Suppress("UNCHECKED_CAST")
        val candidates = strTree.query(userPoint.envelopeInternal) as List<IndexedPub>
        if (candidates.isEmpty()) return emptyList()

        return candidates
            .filter { indexed ->
                try {
                    indexed.bufferedJts.covers(userPoint)
                } catch (_: Exception) {
                    false
                }
            }
            .sortedBy { it.orderIndex }
    }

    fun queryContaining(longitude: Double, latitude: Double): List<Pub> {
        return queryIndexedContaining(longitude, latitude).map { it.pub }
    }

    fun queryContaining(point: Point): List<Pub> {
        return queryContaining(point.longitude(), point.latitude())
    }

    companion object {
        const val POLYGON_BUFFER_DEGREES = 0.00001
        const val POINT_BUFFER_DEGREES = 0.00010

        val EMPTY = SpatialPubIndex(
            indexedPubs = emptyList(),
            displayFeatures = emptyList(),
            strTree = STRtree().apply { build() },
            geometryFactory = GeometryFactory()
        )

        fun build(
            pubs: List<Pub>,
            geometryFactory: GeometryFactory = GeometryFactory()
        ): SpatialPubIndex {
            if (pubs.isEmpty()) return EMPTY

            val strTree = STRtree()
            val indexedPubs = ArrayList<IndexedPub>(pubs.size)
            val displayFeatures = ArrayList<Feature>(pubs.size)

            pubs.forEachIndexed { index, pub ->
                val geometry = pub.feature.geometry() ?: return@forEachIndexed

                val jtsGeom: JtsGeometry? = try {
                    when (geometry) {
                        is Point -> geometry.toJts(geometryFactory)
                        is LineString -> geometry.toJts(geometryFactory)
                        is Polygon -> geometry.toJts(geometryFactory)
                        is MultiPolygon -> geometry.toJts(geometryFactory)
                        else -> null
                    }
                } catch (_: Exception) {
                    null
                }

                if (jtsGeom == null) {
                    displayFeatures.add(pub.feature)
                    return@forEachIndexed
                }

                val bufferedJts: JtsGeometry? = try {
                    when (geometry) {
                        is Polygon, is MultiPolygon -> jtsGeom.buffer(POLYGON_BUFFER_DEGREES)
                        is Point -> jtsGeom.buffer(POINT_BUFFER_DEGREES)
                        is LineString -> jtsGeom.coordinate?.let { firstCoord ->
                            geometryFactory.createPoint(firstCoord).buffer(POINT_BUFFER_DEGREES)
                        }
                        else -> null
                    }
                } catch (_: Exception) {
                    null
                }

                val bufferedMapbox = try {
                    bufferedJts?.toMapbox()
                } catch (_: Exception) {
                    null
                }

                val displayFeature = if (bufferedMapbox != null) {
                    Feature.fromGeometry(
                        bufferedMapbox,
                        pub.feature.properties(),
                        pub.feature.id()
                    )
                } else {
                    pub.feature
                }
                displayFeatures.add(displayFeature)

                val centroid = try {
                    val centroidGeom = jtsGeom.centroid
                    if (!centroidGeom.isEmpty) {
                        Point.fromLngLat(centroidGeom.x, centroidGeom.y)
                    } else {
                        null
                    }
                } catch (_: Exception) {
                    null
                }

                if (bufferedJts != null && !bufferedJts.isEmpty) {
                    val key = pub.id?.takeIf { it.isNotBlank() } ?: "pub_$index"
                    val indexedPub = IndexedPub(
                        key = key,
                        pub = pub,
                        bufferedJts = bufferedJts,
                        bufferedFeature = displayFeature,
                        centroid = centroid,
                        orderIndex = index
                    )
                    indexedPubs.add(indexedPub)
                    strTree.insert(bufferedJts.envelopeInternal, indexedPub)
                }
            }

            strTree.build()
            return SpatialPubIndex(
                indexedPubs = indexedPubs,
                displayFeatures = displayFeatures,
                strTree = strTree,
                geometryFactory = geometryFactory
            )
        }
    }
}
