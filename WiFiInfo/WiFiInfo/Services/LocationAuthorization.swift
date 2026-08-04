import CoreLocation
import Foundation

/// Thin wrapper around `CLLocationManager`.
///
/// The app never asks for a position — location access is purely the gate iOS
/// puts in front of the SSID/BSSID of the network you're joined to.
@MainActor
final class LocationAuthorization: NSObject, ObservableObject {
    @Published private(set) var status: CLAuthorizationStatus

    /// Fires whenever the user answers the prompt or changes the setting.
    var onChange: (() -> Void)?

    private let manager = CLLocationManager()

    override init() {
        status = manager.authorizationStatus
        super.init()
        manager.delegate = self
    }

    var isAuthorized: Bool {
        status == .authorizedWhenInUse || status == .authorizedAlways
    }

    var explanation: String? {
        switch status {
        case .notDetermined:
            return "iOS requires location access before an app may read the name of the Wi-Fi network you're on."
        case .denied, .restricted:
            return "Location access is off, so iOS won't reveal the Wi-Fi network name. Everything else below still works."
        default:
            return nil
        }
    }

    func requestIfNeeded() {
        guard status == .notDetermined else { return }
        manager.requestWhenInUseAuthorization()
    }
}

extension LocationAuthorization: CLLocationManagerDelegate {
    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        let newStatus = manager.authorizationStatus
        Task { @MainActor in
            guard newStatus != status else { return }
            status = newStatus
            onChange?()
        }
    }
}
