package com.roadshield.app.data

import android.content.Context
import com.roadshield.app.engine.CameraRecord
import org.json.JSONObject

data class CameraBundleInfo(
    val releaseVersion: String,
    val region: String,
    val generatedAt: String,
    val sha256: String,
    val cameras: List<CameraRecord>,
    val decommissionedCameras: List<CameraRecord> = emptyList(),
)

/**
 * Loads the verified offline Bay Area camera release bundle from app assets.
 * Zero network dependency during driving sessions.
 */
object CameraBundleRepository {
    @Volatile
    private var cached: CameraBundleInfo? = null

    fun loadVerifiedBundle(context: Context): CameraBundleInfo {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val raw = context.assets.open("bay_area_cameras.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val arr = root.getJSONArray("cameras")
            val list = parseArray(arr)
            val decommArr = root.optJSONArray("decommissioned_cameras")
            val decommList = if (decommArr != null) parseArray(decommArr) else emptyList()
            val info = CameraBundleInfo(
                releaseVersion = root.optString("release_version", "unknown"),
                region = root.optString("region", "us-ca-bay-area"),
                generatedAt = root.optString("generated_at", ""),
                sha256 = root.optString("sha256", ""),
                cameras = list,
                decommissionedCameras = decommList,
            )
            cached = info
            return info
        }
    }

    private fun parseArray(arr: org.json.JSONArray): List<CameraRecord> {
        val list = ArrayList<CameraRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list += CameraRecord(
                id = obj.getString("id"),
                latitude = obj.getDouble("latitude"),
                longitude = obj.getDouble("longitude"),
                category = obj.getString("category"),
                operationalStatus = obj.getString("operational_status"),
                municipality = obj.optString("municipality", "San Francisco"),
                roadName = obj.optString("road_name").takeIf { it.isNotBlank() && it != "null" },
                enforcedBearingDeg = if (obj.isNull("enforced_bearing_deg")) null else obj.getDouble("enforced_bearing_deg"),
                bidirectional = obj.optBoolean("bidirectional", false),
                postedSpeedLimitMph = if (obj.isNull("posted_speed_limit_mph")) null else obj.getInt("posted_speed_limit_mph"),
                sourceId = obj.optString("source_id", "datasf"),
                lastSourceCheckAt = obj.optString("last_source_check_at", ""),
                isSynthetic = obj.optBoolean("is_synthetic", false),
                enforcesRightTurnOnRed = obj.optBoolean(
                    "enforces_right_turn_on_red",
                    obj.getString("category") == "red_light" && obj.optString("state_code", "CA") == "CA",
                ),
            )
        }
        return list
    }
}
