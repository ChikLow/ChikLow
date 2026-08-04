import Combine
import Foundation
import SwiftUI
import UIKit

/// Cancels the task it holds when it is released.
private final class CancelBox {
    var task: Task<Void, Never>?
    deinit { task?.cancel() }
}

@MainActor
final class WiFiViewModel: ObservableObject {
    @Published private(set) var snapshot = WiFiSnapshot()
    @Published private(set) var isRefreshing = false
    @Published private(set) var publicIP: String?
    @Published private(set) var isLoadingPublicIP = false
    @Published var errorMessage: String?

    @Published private(set) var locationStatusText: String?
    @Published private(set) var needsLocationPrompt = false

    private let wifiProvider = WiFiInfoProvider()
    private let publicIPService = PublicIPService()
    private let pathMonitor = PathMonitor()
    private let location = LocationAuthorization()

    /// Holds the monitor task so it is cancelled when the view model goes away,
    /// without a `deinit` that would have to reach back into main-actor state.
    private let monitorTask = CancelBox()

    init() {
        syncLocationState()
        location.onChange = { [weak self] in
            guard let self else { return }
            self.syncLocationState()
            Task { await self.refresh() }
        }
        start()
    }

    /// Begins watching the network path; every change triggers a re-read of the
    /// interface tables so the UI stays live when Wi-Fi comes and goes.
    private func start() {
        monitorTask.task = Task { [weak self] in
            guard let self else { return }
            for await status in self.pathMonitor.updates() {
                self.snapshot.connection = status
                await self.refresh()
            }
        }
    }

    func requestLocationAccessIfNeeded() {
        location.requestIfNeeded()
    }

    func openSettings() {
        guard let url = URL(string: UIApplication.openSettingsURLString) else { return }
        UIApplication.shared.open(url)
    }

    func refresh() async {
        isRefreshing = true
        defer { isRefreshing = false }

        let network = await wifiProvider.currentNetwork()

        // getifaddrs / sysctl are cheap but synchronous — keep them off the main thread.
        let interfaces = await Task.detached(priority: .userInitiated) { () -> (InterfaceAddresses?, InterfaceAddresses?, String?) in
            (
                NetworkInterfaceReader.addresses(for: NetworkInterfaceReader.wifiInterfaceName),
                NetworkInterfaceReader.addresses(for: NetworkInterfaceReader.cellularInterfaceName),
                NetworkInterfaceReader.defaultGatewayIPv4()
            )
        }.value

        snapshot.network = network
        snapshot.wifiInterface = interfaces.0
        snapshot.cellularInterface = interfaces.1
        snapshot.gatewayIPv4 = interfaces.2
        snapshot.capturedAt = Date()

        syncLocationState()
    }

    func fetchPublicIP() async {
        isLoadingPublicIP = true
        defer { isLoadingPublicIP = false }
        do {
            publicIP = try await publicIPService.fetch()
        } catch {
            errorMessage = error.localizedDescription
        }
    }

    func clearPublicIP() {
        publicIP = nil
    }

    private func syncLocationState() {
        locationStatusText = location.explanation
        needsLocationPrompt = !location.isAuthorized
    }

    // MARK: - Derived display values

    var ssidDisplay: String {
        if let ssid = snapshot.network?.ssid { return ssid }
        return snapshot.connection.kind == .wifi ? "Wi-Fi network" : snapshot.connection.kind.rawValue
    }

    var subtitle: String {
        guard snapshot.connection.isConnected else { return "No network connection" }
        if snapshot.network == nil, snapshot.connection.kind == .wifi {
            return "Connected — network name hidden by iOS"
        }
        return "Connected over \(snapshot.connection.kind.rawValue)"
    }

    var lastUpdatedText: String {
        let formatter = DateFormatter()
        formatter.timeStyle = .medium
        return "Updated \(formatter.string(from: snapshot.capturedAt))"
    }
}
