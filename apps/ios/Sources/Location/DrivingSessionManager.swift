#if canImport(CoreLocation)
import CoreLocation
import Combine

/// Adaptive CoreLocation driving session manager (Eco vs. High-Precision mode)
/// with full background support alongside Apple Maps / Google Maps / CarPlay.
public final class DrivingSessionManager: NSObject, ObservableObject, CLLocationManagerDelegate {
    @Published public private(set) var isActive: Bool = false
    @Published public private(set) var speedMph: Int = 0
    @Published public private(set) var gpsPowerMode: String = "Eco"
    @Published public private(set) var activeAlert: AlertEvent?

    private let locationManager = CLLocationManager()
    private let alertEngine = AlertEngine()
    private let audioManager = AudioAlertManager()
    private var cameras: [CameraRecord] = []
    private var mySpots: [MySpot] = []
    private var isHighPrecision = false

    public override init() {
        super.init()
        locationManager.delegate = self
        locationManager.activityType = .automotiveNavigation
        locationManager.pausesLocationUpdatesAutomatically = false
    }

    public func startSession(cameras: [CameraRecord], mySpots: [MySpot]) {
        self.cameras = cameras
        self.mySpots = mySpots
        alertEngine.reset()
        locationManager.requestAlwaysAuthorization()
        locationManager.allowsBackgroundLocationUpdates = true
        applyPowerMode(highPrecision: false)
        locationManager.startUpdatingLocation()
        isActive = true
    }

    public func stopSession() {
        locationManager.stopUpdatingLocation()
        isActive = false
        activeAlert = nil
    }

    private func applyPowerMode(highPrecision: Bool) {
        isHighPrecision = highPrecision
        locationManager.desiredAccuracy = highPrecision
            ? kCLLocationAccuracyBestForNavigation
            : kCLLocationAccuracyHundredMeters
        locationManager.distanceFilter = highPrecision ? 5 : 30
        gpsPowerMode = highPrecision ? "Precision" : "Eco"
    }

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let loc = locations.last, loc.horizontalAccuracy >= 0 else { return }
        let fix = GpsFix(
            lat: loc.coordinate.latitude,
            lon: loc.coordinate.longitude,
            speedMps: max(0, loc.speed),
            bearingDeg: max(0, loc.course),
            accuracyM: loc.horizontalAccuracy,
            timestampMs: Int64(loc.timestamp.timeIntervalSince1970 * 1000)
        )
        speedMph = Int(fix.speedMph)

        let needHigh = alertEngine.needsHighPrecisionGPS(
            lat: fix.lat,
            lon: fix.lon,
            cameras: cameras,
            mySpots: mySpots
        )
        if needHigh != isHighPrecision {
            applyPowerMode(highPrecision: needHigh)
        }

        let events = alertEngine.evaluate(fix: fix, cameras: cameras, mySpots: mySpots)
        if let first = events.first {
            activeAlert = first
            audioManager.speakAlert(first.voicePrompt)
        }
    }
}
#endif
