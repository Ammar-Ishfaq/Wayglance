package com.ammarishfaq.wayglance.core.common

object Constants {
    const val DEFAULT_WS_PORT = 81
    /** mDNS name the firmware announces; "Find device" on the Connect screen fills in the IP. */
    const val DEFAULT_DEVICE_HOST = "wayglance.local"
    const val DEVICE_SERVICE_TYPE = "_wayglance._tcp."
    const val OLED_WIDTH = 128
    const val OLED_HEIGHT = 64
    const val OLED_FRAME_BYTES = (OLED_WIDTH * OLED_HEIGHT) / 8

    const val SNAPSHOT_WIDTH = 256
    const val SNAPSHOT_HEIGHT = 128

    const val MAP_DEFAULT_ZOOM = 16.0

    /** Neutral fallback centre when there is neither a fix nor a route yet (Atlantic, 0,0). */
    const val FALLBACK_LAT = 0.0
    const val FALLBACK_LON = 0.0

    const val MAP_UPDATE_THROTTLE_MS = 3000L
    const val NAV_TEXT_INTERVAL_MS = 4000L
    const val SNAPSHOT_TIMEOUT_MS = 8000L

    const val RECONNECT_BASE_DELAY_MS = 1000L
    const val RECONNECT_MAX_DELAY_MS = 15000L

    const val ATTRIBUTION = "© OpenStreetMap contributors"

    // DEV-ONLY public endpoints. These servers are NOT licensed for production or
    // commercial traffic (see docs/COMMERCIAL_SAFETY.md). Configure your own
    // self-hosted or licensed endpoints in Settings before shipping.
    const val DEFAULT_TILE_URL_TEMPLATE = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    const val DEFAULT_GEOCODE_BASE_URL = "https://nominatim.openstreetmap.org"
    const val DEFAULT_ROUTE_BASE_URL = "https://router.project-osrm.org"
    const val DEFAULT_USER_AGENT = "Wayglance/1.0"

    /**
     * Vector tiles (OpenMapTiles schema) for the crisp 1-bit OLED render. OpenFreeMap is free with
     * no key and allows commercial use; attribution is in docs/ATTRIBUTION.md.
     */
    const val DEFAULT_VECTOR_TILEJSON_URL = "https://tiles.openfreemap.org/planet"
    const val VECTOR_ATTRIBUTION = "OpenFreeMap © OpenMapTiles Data from OpenStreetMap"

    /** Full credit line shown in the UI: OSM data plus the vector tiles used for the OLED. */
    const val MAP_CREDITS = "Map data: © OpenStreetMap contributors (ODbL) · OLED map: $VECTOR_ATTRIBUTION"
}
