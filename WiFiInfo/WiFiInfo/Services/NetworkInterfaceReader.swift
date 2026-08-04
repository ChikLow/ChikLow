import Foundation

/// BSD-level lookups that the high-level frameworks don't expose:
/// per-interface addresses (`getifaddrs`) and the default route (`sysctl`).
enum NetworkInterfaceReader {

    /// `en0` is Wi-Fi on iOS hardware, `pdp_ip0` is the cellular WWAN interface.
    static let wifiInterfaceName = "en0"
    static let cellularInterfaceName = "pdp_ip0"

    static func addresses(for interfaceName: String) -> InterfaceAddresses? {
        var head: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&head) == 0, let first = head else { return nil }
        defer { freeifaddrs(head) }

        var result = InterfaceAddresses(name: interfaceName)

        for pointer in sequence(first: first, next: { $0.pointee.ifa_next }) {
            let interface = pointer.pointee
            guard let addr = interface.ifa_addr,
                  String(cString: interface.ifa_name) == interfaceName else { continue }

            // Skip interfaces that are down or have no assigned address.
            let flags = Int32(interface.ifa_flags)
            guard flags & IFF_UP != 0 else { continue }

            switch Int32(addr.pointee.sa_family) {
            case AF_INET:
                result.ipv4 = string(from: addr)
                result.netmask = interface.ifa_netmask.flatMap(string(from:))
                if flags & IFF_BROADCAST != 0 {
                    result.broadcast = interface.ifa_dstaddr.flatMap(string(from:))
                }
            case AF_INET6:
                if let value = string(from: addr) {
                    // Strip the scope suffix (`%en0`) that link-local addresses carry.
                    result.ipv6.append(value.components(separatedBy: "%").first ?? value)
                }
            default:
                break
            }
        }

        return result.isEmpty ? nil : result
    }

    private static func string(from addr: UnsafeMutablePointer<sockaddr>) -> String? {
        var host = [CChar](repeating: 0, count: Int(NI_MAXHOST))
        let length = socklen_t(addr.pointee.sa_len)
        guard getnameinfo(addr, length, &host, socklen_t(host.count), nil, 0, NI_NUMERICHOST) == 0 else {
            return nil
        }
        let value = String(cString: host)
        return value.isEmpty ? nil : value
    }

    // MARK: - Default gateway

    /// Walks the kernel routing table and returns the gateway of the IPv4
    /// default route (destination 0.0.0.0), i.e. the router this device uses.
    static func defaultGatewayIPv4() -> String? {
        var mib: [Int32] = [CTL_NET, PF_ROUTE, 0, AF_INET, NET_RT_FLAGS, RTF_GATEWAY]
        var size = 0
        guard sysctl(&mib, u_int(mib.count), nil, &size, nil, 0) == 0, size > 0 else { return nil }

        var buffer = [UInt8](repeating: 0, count: size)
        guard sysctl(&mib, u_int(mib.count), &buffer, &size, nil, 0) == 0 else { return nil }

        return buffer.withUnsafeBytes { raw -> String? in
            let headerSize = MemoryLayout<rt_msghdr>.size
            var offset = 0

            while offset + headerSize <= size {
                let header = raw.loadUnaligned(fromByteOffset: offset, as: rt_msghdr.self)
                let messageLength = Int(header.rtm_msglen)
                guard messageLength >= headerSize, offset + messageLength <= size else { break }
                defer { offset += messageLength }

                guard header.rtm_flags & RTF_GATEWAY != 0,
                      header.rtm_addrs & RTA_DST != 0,
                      header.rtm_addrs & RTA_GATEWAY != 0 else { continue }

                // Addresses follow the header, in RTAX_* order, only for the
                // bits set in rtm_addrs, each padded to a 4-byte boundary.
                var cursor = offset + headerSize
                var destinationIsDefault = false

                for index in 0..<RTAX_MAX {
                    guard header.rtm_addrs & (1 << index) != 0 else { continue }
                    guard cursor + MemoryLayout<sockaddr>.size <= size else { break }

                    let sa = raw.loadUnaligned(fromByteOffset: cursor, as: sockaddr.self)

                    if index == RTAX_DST {
                        // A default route's destination is 0.0.0.0, which the
                        // kernel may encode as a zero-length sockaddr.
                        destinationIsDefault = sa.sa_len == 0 || ipv4(from: raw, at: cursor) == "0.0.0.0"
                    } else if index == RTAX_GATEWAY, destinationIsDefault,
                              let gateway = ipv4(from: raw, at: cursor) {
                        return gateway
                    }

                    cursor += roundUp(Int(sa.sa_len))
                }
            }
            return nil
        }
    }

    /// Route message sockaddrs are padded up to a multiple of sizeof(uint32_t),
    /// and a zero-length sockaddr still occupies one padding unit.
    private static func roundUp(_ length: Int) -> Int {
        let unit = MemoryLayout<UInt32>.size
        return length > 0 ? (1 + ((length - 1) | (unit - 1))) : unit
    }

    private static func ipv4(from raw: UnsafeRawBufferPointer, at offset: Int) -> String? {
        guard offset + MemoryLayout<sockaddr_in>.size <= raw.count else { return nil }
        let sin = raw.loadUnaligned(fromByteOffset: offset, as: sockaddr_in.self)
        guard sin.sin_family == UInt8(AF_INET) else { return nil }

        var address = sin.sin_addr
        var text = [CChar](repeating: 0, count: Int(INET_ADDRSTRLEN))
        guard inet_ntop(AF_INET, &address, &text, socklen_t(INET_ADDRSTRLEN)) != nil else { return nil }
        return String(cString: text)
    }
}
