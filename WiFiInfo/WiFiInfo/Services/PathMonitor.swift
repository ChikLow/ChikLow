import Foundation
import Network

/// Wraps `NWPathMonitor` as an async stream of `ConnectionStatus` values.
struct PathMonitor {
    func updates() -> AsyncStream<ConnectionStatus> {
        AsyncStream { continuation in
            let monitor = NWPathMonitor()
            let queue = DispatchQueue(label: "com.chiklow.wifiinfo.path-monitor")

            monitor.pathUpdateHandler = { path in
                continuation.yield(Self.summarize(path))
            }
            continuation.onTermination = { _ in monitor.cancel() }
            monitor.start(queue: queue)
        }
    }

    private static func summarize(_ path: NWPath) -> ConnectionStatus {
        ConnectionStatus(
            kind: kind(of: path),
            isConnected: path.status == .satisfied,
            isExpensive: path.isExpensive,
            isConstrained: path.isConstrained,
            supportsIPv4: path.supportsIPv4,
            supportsIPv6: path.supportsIPv6,
            supportsDNS: path.supportsDNS
        )
    }

    private static func kind(of path: NWPath) -> ConnectionStatus.Kind {
        guard path.status == .satisfied else { return .none }
        if path.usesInterfaceType(.wifi) { return .wifi }
        if path.usesInterfaceType(.cellular) { return .cellular }
        if path.usesInterfaceType(.wiredEthernet) { return .wired }
        if path.usesInterfaceType(.loopback) { return .loopback }
        return .other
    }
}
