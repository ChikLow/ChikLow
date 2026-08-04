import SwiftUI
import UIKit

struct ContentView: View {
    @EnvironmentObject private var viewModel: WiFiViewModel

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    HeaderCard()

                    if viewModel.needsLocationPrompt, let message = viewModel.locationStatusText {
                        LocationBanner(message: message)
                    }

                    connectionCard
                    networkCard
                    addressCard
                    publicIPCard

                    Text(viewModel.lastUpdatedText)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .padding(.top, 4)
                }
                .padding(.horizontal)
                .padding(.bottom, 24)
            }
            .background(Color(.systemGroupedBackground))
            .navigationTitle("Wi-Fi Info")
            .refreshable { await viewModel.refresh() }
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button {
                        Task { await viewModel.refresh() }
                    } label: {
                        Image(systemName: "arrow.clockwise")
                    }
                    .disabled(viewModel.isRefreshing)
                    .accessibilityLabel("Refresh")
                }
            }
            .task {
                viewModel.requestLocationAccessIfNeeded()
                await viewModel.refresh()
            }
            .alert(
                "Something went wrong",
                isPresented: Binding(
                    get: { viewModel.errorMessage != nil },
                    set: { if !$0 { viewModel.errorMessage = nil } }
                ),
                actions: { Button("OK", role: .cancel) {} },
                message: { Text(viewModel.errorMessage ?? "") }
            )
        }
    }

    // MARK: - Cards

    private var connectionCard: some View {
        let connection = viewModel.snapshot.connection
        return InfoCard(title: "Connection", systemImage: "antenna.radiowaves.left.and.right") {
            InfoRow(label: "Status", value: connection.isConnected ? "Online" : "Offline")
            InfoRow(label: "Interface", value: connection.kind.rawValue)
            InfoRow(label: "IPv4", value: connection.supportsIPv4 ? "Supported" : "Unavailable")
            InfoRow(label: "IPv6", value: connection.supportsIPv6 ? "Supported" : "Unavailable")
            InfoRow(label: "DNS", value: connection.supportsDNS ? "Available" : "Unavailable")
            InfoRow(label: "Metered", value: connection.isExpensive ? "Yes" : "No")
            InfoRow(
                label: "Low Data Mode",
                value: connection.isConstrained ? "On" : "Off",
                isLast: true
            )
        }
    }

    @ViewBuilder
    private var networkCard: some View {
        InfoCard(title: "Wi-Fi Network", systemImage: "wifi") {
            if let network = viewModel.snapshot.network {
                InfoRow(label: "SSID", value: network.ssid, isCopyable: true)
                InfoRow(label: "BSSID", value: network.bssid ?? "—", isCopyable: network.bssid != nil)
                if let security = network.security {
                    InfoRow(label: "Security", value: security)
                } else if let isSecure = network.isSecure {
                    InfoRow(label: "Security", value: isSecure ? "Encrypted" : "Open (no encryption)")
                }
                if let strength = network.signalStrength {
                    InfoRow(label: "Signal", value: "\(Int(strength * 100))%")
                }
                InfoRow(
                    label: "Joined",
                    value: (network.isAutoJoined ?? false) ? "Automatically" : "Manually",
                    isLast: true
                )
            } else {
                EmptyStateRow(
                    text: viewModel.snapshot.connection.kind == .wifi
                        ? "iOS won't share the network name right now. Grant location access, or run on a real device — the Simulator never reports one."
                        : "Not connected to Wi-Fi."
                )
            }
        }
    }

    @ViewBuilder
    private var addressCard: some View {
        let snapshot = viewModel.snapshot
        InfoCard(title: "Addresses", systemImage: "number") {
            if let wifi = snapshot.wifiInterface {
                InfoRow(label: "IP address (\(wifi.name))", value: wifi.ipv4 ?? "—", isCopyable: wifi.ipv4 != nil)
                if let netmask = wifi.netmask {
                    InfoRow(label: "Subnet mask", value: netmask)
                }
                if let subnet = wifi.subnet {
                    InfoRow(label: "Subnet", value: subnet)
                }
                if let broadcast = wifi.broadcast {
                    InfoRow(label: "Broadcast", value: broadcast)
                }
                ForEach(Array(wifi.ipv6.enumerated()), id: \.offset) { index, address in
                    InfoRow(
                        label: wifi.ipv6.count > 1 ? "IPv6 \(index + 1)" : "IPv6",
                        value: address,
                        isCopyable: true
                    )
                }
            } else {
                EmptyStateRow(text: "No addresses assigned to the Wi-Fi interface.")
            }

            if let cellular = snapshot.cellularInterface, let ip = cellular.ipv4 {
                InfoRow(label: "Cellular IP (\(cellular.name))", value: ip, isCopyable: true)
            }

            InfoRow(
                label: "Router",
                value: snapshot.gatewayIPv4 ?? "—",
                isCopyable: snapshot.gatewayIPv4 != nil,
                isLast: true
            )
        }
    }

    private var publicIPCard: some View {
        InfoCard(title: "Public IP", systemImage: "globe") {
            if let ip = viewModel.publicIP {
                InfoRow(label: "Address", value: ip, isCopyable: true)
                Button("Clear") { viewModel.clearPublicIP() }
                    .font(.subheadline)
                    .padding(.top, 4)
            } else {
                Text("Looks up how the internet sees this device. This is the only request that leaves your phone.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Button {
                    Task { await viewModel.fetchPublicIP() }
                } label: {
                    if viewModel.isLoadingPublicIP {
                        ProgressView()
                    } else {
                        Text("Look up public IP")
                    }
                }
                .buttonStyle(.borderedProminent)
                .disabled(viewModel.isLoadingPublicIP)
                .padding(.top, 8)
            }
        }
    }
}

// MARK: - Header

private struct HeaderCard: View {
    @EnvironmentObject private var viewModel: WiFiViewModel

    var body: some View {
        VStack(spacing: 10) {
            Image(systemName: icon)
                .font(.system(size: 44, weight: .semibold))
                .symbolRenderingMode(.hierarchical)
                .foregroundStyle(.white)

            Text(viewModel.ssidDisplay)
                .font(.title2.bold())
                .foregroundStyle(.white)
                .multilineTextAlignment(.center)

            Text(viewModel.subtitle)
                .font(.subheadline)
                .foregroundStyle(.white.opacity(0.85))
                .multilineTextAlignment(.center)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 28)
        .background(
            LinearGradient(
                colors: gradient,
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
        )
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
    }

    private var icon: String {
        switch viewModel.snapshot.connection.kind {
        case .wifi: return "wifi"
        case .cellular: return "antenna.radiowaves.left.and.right"
        case .wired: return "cable.connector"
        case .loopback, .other: return "network"
        case .none: return "wifi.slash"
        }
    }

    private var gradient: [Color] {
        viewModel.snapshot.connection.isConnected
            ? [Color.blue, Color.indigo]
            : [Color.gray, Color.secondary]
    }
}

private struct LocationBanner: View {
    @EnvironmentObject private var viewModel: WiFiViewModel
    let message: String

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("Network name unavailable", systemImage: "location.slash")
                .font(.subheadline.weight(.semibold))
            Text(message)
                .font(.footnote)
                .foregroundStyle(.secondary)
            Button("Open Settings") { viewModel.openSettings() }
                .font(.subheadline.weight(.semibold))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(Color(.secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

#Preview {
    ContentView()
        .environmentObject(WiFiViewModel())
}
