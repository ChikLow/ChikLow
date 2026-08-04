import Foundation
import NetworkExtension

/// Reads the currently joined Wi-Fi network.
///
/// `NEHotspotNetwork.fetchCurrent` returns nil unless all of these hold:
///  - the app is signed with the "Access WiFi Information" capability,
///  - location authorization is at least When-In-Use and Location Services are on,
///  - the device is actually associated with a Wi-Fi network (never true on Simulator).
struct WiFiInfoProvider {
    func currentNetwork() async -> WiFiNetwork? {
        await withCheckedContinuation { continuation in
            NEHotspotNetwork.fetchCurrent { network in
                guard let network else {
                    continuation.resume(returning: nil)
                    return
                }
                continuation.resume(returning: Self.map(network))
            }
        }
    }

    private static func map(_ network: NEHotspotNetwork) -> WiFiNetwork {
        var security: String?
        var isSecure: Bool? = network.isSecure

        if #available(iOS 15.0, *) {
            security = describe(network.securityType)
            if network.securityType == .open { isSecure = false }
        }

        // The signal is only filled in for HotspotHelper apps; 0 means "unknown"
        // rather than "no signal", so surface it as nil.
        let strength = network.signalStrength
        return WiFiNetwork(
            ssid: network.ssid,
            bssid: network.bssid.isEmpty ? nil : network.bssid,
            signalStrength: strength > 0 ? strength : nil,
            isSecure: isSecure,
            security: security,
            isAutoJoined: network.didAutoJoin
        )
    }

    @available(iOS 15.0, *)
    private static func describe(_ type: NEHotspotNetworkSecurityType) -> String? {
        switch type {
        case .open: return "Open (no encryption)"
        case .WEP: return "WEP"
        case .personal: return "WPA/WPA2/WPA3 Personal"
        case .enterprise: return "WPA/WPA2/WPA3 Enterprise"
        case .unknown: return nil
        @unknown default: return nil
        }
    }
}
