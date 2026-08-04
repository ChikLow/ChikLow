import Foundation

/// Identity of the Wi-Fi network the device is currently joined to.
/// Populated from `NEHotspotNetwork.fetchCurrent`, which needs both the
/// "Access WiFi Information" entitlement and When-In-Use location access.
struct WiFiNetwork: Equatable {
    var ssid: String
    var bssid: String?
    /// 0.0 ... 1.0. Only meaningful inside a HotspotHelper context, so it is
    /// usually 0 for a regular app — treat `nil` as "not reported".
    var signalStrength: Double?
    var isSecure: Bool?
    var security: String?
    var isAutoJoined: Bool?
}

/// IPv4/IPv6 addresses bound to a single BSD interface (e.g. `en0`).
struct InterfaceAddresses: Equatable {
    var name: String
    var ipv4: String?
    var netmask: String?
    var broadcast: String?
    var ipv6: [String] = []

    var isEmpty: Bool { ipv4 == nil && ipv6.isEmpty }

    /// CIDR prefix length derived from the dotted-quad netmask, e.g. 24.
    var prefixLength: Int? {
        guard let netmask, let packed = IPv4.packed(netmask) else { return nil }
        return packed.nonzeroBitCount
    }

    /// Network address in CIDR form, e.g. `192.168.1.0/24`.
    var subnet: String? {
        guard let ipv4, let netmask,
              let ip = IPv4.packed(ipv4), let mask = IPv4.packed(netmask),
              let prefix = prefixLength else { return nil }
        return "\(IPv4.string(ip & mask))/\(prefix)"
    }
}

/// Snapshot of the transport the system is currently routing traffic over.
struct ConnectionStatus: Equatable {
    enum Kind: String {
        case wifi = "Wi-Fi"
        case cellular = "Cellular"
        case wired = "Wired"
        case loopback = "Loopback"
        case other = "Other"
        case none = "Offline"
    }

    var kind: Kind = .none
    var isConnected: Bool = false
    var isExpensive: Bool = false
    var isConstrained: Bool = false
    var supportsIPv4: Bool = false
    var supportsIPv6: Bool = false
    var supportsDNS: Bool = false
}

/// Everything the UI renders, captured at a single point in time.
struct WiFiSnapshot: Equatable {
    var connection = ConnectionStatus()
    var network: WiFiNetwork?
    var wifiInterface: InterfaceAddresses?
    var cellularInterface: InterfaceAddresses?
    var gatewayIPv4: String?
    var capturedAt = Date()
}

enum IPv4 {
    /// Parses a dotted-quad string into host-order bits. Returns nil if malformed.
    static func packed(_ address: String) -> UInt32? {
        let parts = address.split(separator: ".", omittingEmptySubsequences: false)
        guard parts.count == 4 else { return nil }
        var result: UInt32 = 0
        for part in parts {
            guard let octet = UInt8(part) else { return nil }
            result = (result << 8) | UInt32(octet)
        }
        return result
    }

    static func string(_ packed: UInt32) -> String {
        "\((packed >> 24) & 0xFF).\((packed >> 16) & 0xFF).\((packed >> 8) & 0xFF).\(packed & 0xFF)"
    }
}
