import Foundation

public struct GpsFix {
    public let lat: Double
    public let lon: Double
    public let speedMps: Double
    public let bearingDeg: Double
    public let accuracyM: Double
    public let timestampMs: Int64

    public var speedMph: Double { speedMps * 2.23694 }
}

public enum AlertSourceType: String {
    case verifiedCamera = "verified_camera"
    case mySpot = "my_spot"
    case communitySpot = "community_spot"
}

public struct CameraRecord: Identifiable {
    public let id: String
    public let latitude: Double
    public let longitude: Double
    public let category: String
    public let operationalStatus: String
    public let roadName: String?
    public let enforcedBearingDeg: Double?
    public let bidirectional: Bool
    public let postedSpeedLimitMph: Int?
    public let enforcesRightTurnOnRed: Bool
}

public struct MySpot: Identifiable {
    public let id: String
    public let name: String
    public let latitude: Double
    public let longitude: Double
    public let comment: String?
    public let isSharedCommunity: Bool
    public let isCommunityContributed: Bool
    public let alertRadiusMeters: Int
    public let useDynamicDistance: Bool
    public let enforcedBearingDeg: Double?
    public let enabled: Bool
}

public struct AlertEvent: Identifiable {
    public var id: String { targetId }
    public let targetId: String
    public let sourceType: AlertSourceType
    public let title: String
    public let voicePrompt: String
    public let distanceMeters: Double
    public let isSpeedEscalated: Bool
}

/// Deterministic local-first Alert Engine v2 (Swift parity with Android & Python).
public final class AlertEngine {
    private static let earthRadiusM = 6_371_000.0
    private static let gridCellDeg = 0.05
    private static let maxGpsAccuracyM = 35.0
    private static let minMovingSpeedMps = 2.2
    private static let maxApproachAngleDeg = 35.0
    private static let maxCameraCrossTrackM = 35.0
    private static let maxMySpotCrossTrackM = 75.0
    private static let maxDirectionDiffDeg = 40.0
    public static let approachHighPrecisionRadiusM = 1_500.0

    private let cooldownMs: Int64
    private var lastAlertedAt: [String: Int64] = [:]

    public init(cooldownMs: Int64 = 90_000) {
        self.cooldownMs = cooldownMs
    }

    public func reset() {
        lastAlertedAt.removeAll()
    }

    public func evaluate(
        fix: GpsFix,
        cameras: [CameraRecord],
        mySpots: [MySpot],
        includeCommunitySpots: Bool = true,
        warningLeadSeconds: Int = 18,
        speedThresholdOffsetMph: Int = 8,
        onlyAlertWhenOverSpeedThreshold: Bool = false,
        useMetricUnits: Bool = false
    ) -> [AlertEvent] {
        guard fix.accuracyM <= Self.maxGpsAccuracyM, fix.speedMps >= Self.minMovingSpeedMps else {
            return []
        }

        var camGrid: [Int64: [CameraRecord]] = [:]
        for cam in cameras where cam.operationalStatus == "verified_active" {
            camGrid[Self.cellKey(cam.latitude, cam.longitude), default: []].append(cam)
        }

        var spotGrid: [Int64: [MySpot]] = [:]
        for spot in mySpots where spot.enabled && (includeCommunitySpots || !spot.isCommunityContributed) {
            spotGrid[Self.cellKey(spot.latitude, spot.longitude), default: []].append(spot)
        }

        var events: [AlertEvent] = []

        for cam in Self.queryNearby(fix.lat, fix.lon, grid: camGrid) {
            if inCooldown(cam.id, nowMs: fix.timestampMs) { continue }
            let alertDist = cam.category == "red_light"
                ? min(500.0, max(200.0, fix.speedMps * Double(warningLeadSeconds)))
                : min(900.0, max(350.0, fix.speedMps * Double(warningLeadSeconds)))

            let dist = Self.haversineMeters(fix.lat, fix.lon, cam.latitude, cam.longitude)
            if dist > alertDist { continue }

            let bearingToCam = Self.initialBearingDeg(fix.lat, fix.lon, cam.latitude, cam.longitude)
            let approachAngle = Self.angleDiffDeg(fix.bearingDeg, bearingToCam)
            if approachAngle > Self.maxApproachAngleDeg { continue }

            let crossTrack = dist * sin(approachAngle * .pi / 180.0)
            if crossTrack > Self.maxCameraCrossTrackM { continue }

            if let enforced = cam.enforcedBearingDeg, !cam.bidirectional {
                if Self.angleDiffDeg(fix.bearingDeg, enforced) > Self.maxDirectionDiffDeg { continue }
            }

            let speedCategories: Set<String> = ["fixed_speed", "school_zone_speed", "work_zone_speed", "combined_red_light_speed"]
            var isEscalated = false
            if speedCategories.contains(cam.category), let limit = cam.postedSpeedLimitMph {
                isEscalated = fix.speedMph >= Double(limit + speedThresholdOffsetMph)
                if onlyAlertWhenOverSpeedThreshold && !isEscalated { continue }
            }

            lastAlertedAt[cam.id] = fix.timestampMs
            events.append(AlertEvent(
                targetId: cam.id,
                sourceType: .verifiedCamera,
                title: cam.roadName ?? "Verified Enforcement Camera",
                voicePrompt: Self.cameraVoicePrompt(cam, isEscalated: isEscalated, useMetric: useMetricUnits),
                distanceMeters: dist,
                isSpeedEscalated: isEscalated
            ))
        }

        for spot in Self.queryNearby(fix.lat, fix.lon, grid: spotGrid) {
            if inCooldown(spot.id, nowMs: fix.timestampMs) { continue }
            let alertDist: Double = spot.useDynamicDistance
                ? max(Double(spot.alertRadiusMeters), min(900.0, max(250.0, fix.speedMps * Double(warningLeadSeconds))))
                : Double(spot.alertRadiusMeters)

            let dist = Self.haversineMeters(fix.lat, fix.lon, spot.latitude, spot.longitude)
            if dist > alertDist { continue }

            let bearingToSpot = Self.initialBearingDeg(fix.lat, fix.lon, spot.latitude, spot.longitude)
            let approachAngle = Self.angleDiffDeg(fix.bearingDeg, bearingToSpot)
            if approachAngle > Self.maxApproachAngleDeg { continue }

            let crossTrack = dist * sin(approachAngle * .pi / 180.0)
            if crossTrack > Self.maxMySpotCrossTrackM { continue }

            if let enforced = spot.enforcedBearingDeg {
                if Self.angleDiffDeg(fix.bearingDeg, enforced) > Self.maxDirectionDiffDeg { continue }
            }

            lastAlertedAt[spot.id] = fix.timestampMs
            let isCommunity = spot.isCommunityContributed
            let voice = isCommunity
                ? "Community awareness spot ahead: \(spot.name). Drive safely."
                : "Approaching your saved awareness location: \(spot.name). Drive safely."
            events.append(AlertEvent(
                targetId: spot.id,
                sourceType: isCommunity ? .communitySpot : .mySpot,
                title: isCommunity ? "Community Spot: \(spot.name)" : "My Spot: \(spot.name)",
                voicePrompt: voice,
                distanceMeters: dist,
                isSpeedEscalated: false
            ))
        }

        return events.sorted { $0.distanceMeters < $1.distanceMeters }
    }

    public func needsHighPrecisionGPS(lat: Double, lon: Double, cameras: [CameraRecord], mySpots: [MySpot]) -> Bool {
        for cam in cameras where cam.operationalStatus == "verified_active" {
            if Self.haversineMeters(lat, lon, cam.latitude, cam.longitude) <= Self.approachHighPrecisionRadiusM {
                return true
            }
        }
        for spot in mySpots where spot.enabled {
            if Self.haversineMeters(lat, lon, spot.latitude, spot.longitude) <= Self.approachHighPrecisionRadiusM {
                return true
            }
        }
        return false
    }

    private func inCooldown(_ id: String, nowMs: Int64) -> Bool {
        guard let prev = lastAlertedAt[id] else { return false }
        return (nowMs - prev) < cooldownMs
    }

    private static func cellKey(_ lat: Double, _ lon: Double) -> Int64 {
        let cx = Int64(floor(lat / gridCellDeg))
        let cy = Int64(floor(lon / gridCellDeg))
        return (cx << 32) | (cy & 0xFFFFFFFF)
    }

    private static func queryNearby<T>(_ lat: Double, _ lon: Double, grid: [Int64: [T]]) -> [T] {
        let cx = Int64(floor(lat / gridCellDeg))
        let cy = Int64(floor(lon / gridCellDeg))
        var out: [T] = []
        for dx in -1...1 {
            for dy in -1...1 {
                let key = ((cx + Int64(dx)) << 32) | ((cy + Int64(dy)) & 0xFFFFFFFF)
                if let bucket = grid[key] { out.append(contentsOf: bucket) }
            }
        }
        return out
    }

    public static func haversineMeters(_ lat1: Double, _ lon1: Double, _ lat2: Double, _ lon2: Double) -> Double {
        let phi1 = lat1 * .pi / 180.0
        let phi2 = lat2 * .pi / 180.0
        let dPhi = (lat2 - lat1) * .pi / 180.0
        let dLam = (lon2 - lon1) * .pi / 180.0
        let a = sin(dPhi / 2) * sin(dPhi / 2) + cos(phi1) * cos(phi2) * sin(dLam / 2) * sin(dLam / 2)
        return 2.0 * earthRadiusM * atan2(sqrt(a), sqrt(1.0 - a))
    }

    public static func initialBearingDeg(_ lat1: Double, _ lon1: Double, _ lat2: Double, _ lon2: Double) -> Double {
        let phi1 = lat1 * .pi / 180.0
        let phi2 = lat2 * .pi / 180.0
        let dLam = (lon2 - lon1) * .pi / 180.0
        let x = sin(dLam) * cos(phi2)
        let y = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLam)
        return (atan2(x, y) * 180.0 / .pi + 360.0).truncatingRemainder(dividingBy: 360.0)
    }

    public static func angleDiffDeg(_ a: Double, _ b: Double) -> Double {
        let diff = abs(((a - b).truncatingRemainder(dividingBy: 360.0) + 360.0).truncatingRemainder(dividingBy: 360.0))
        return diff > 180.0 ? 360.0 - diff : diff
    }

    private static func cameraVoicePrompt(_ cam: CameraRecord, isEscalated: Bool, useMetric: Bool) -> String {
        switch cam.category {
        case "fixed_speed", "school_zone_speed", "work_zone_speed":
            if let limit = cam.postedSpeedLimitMph {
                let val = useMetric ? Int((Double(limit) * 1.60934).rounded()) : limit
                let unit = useMetric ? "kilometers per hour" : "miles per hour"
                return isEscalated
                    ? "Caution, verified speed camera ahead, \(val) \(unit). Slow down."
                    : "Verified speed camera ahead, \(val) \(unit)."
            }
            return "Verified speed camera ahead."
        case "red_light":
            return cam.enforcesRightTurnOnRed
                ? "Verified red light camera ahead. Full stop required on right turn."
                : "Verified red light camera ahead."
        case "express_lane_hov":
            return "Express lane enforcement zone ahead."
        default:
            return "Verified traffic enforcement camera ahead."
        }
    }
}
