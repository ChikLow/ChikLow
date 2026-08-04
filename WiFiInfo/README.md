# Wi-Fi Info

A small SwiftUI iOS app that shows everything the system will tell you about the
network you're currently on: the Wi-Fi network name, your local addresses, the
router you're going through, and (on request) the address the internet sees.

No third-party dependencies. Everything is read from Apple frameworks and the
BSD layer underneath them.

## What it shows

| Card | Fields | Source |
| --- | --- | --- |
| Connection | online/offline, interface type, IPv4/IPv6/DNS support, metered, Low Data Mode | `NWPathMonitor` (Network framework) |
| Wi-Fi Network | SSID, BSSID, security type, signal, auto-joined | `NEHotspotNetwork.fetchCurrent` (NetworkExtension) |
| Addresses | IP, subnet mask, subnet in CIDR, broadcast, IPv6 addresses, cellular IP, router | `getifaddrs(3)` and the routing table via `sysctl(3)` |
| Public IP | outward-facing address | `https://api.ipify.org`, only when you tap the button |

Everything refreshes automatically when the network path changes; pull to
refresh or tap the toolbar button to force a re-read. Tap any value to copy it.

## Running it

1. Open `WiFiInfo.xcodeproj` in Xcode 15 or newer.
2. Select the `WiFiInfo` target → **Signing & Capabilities**, and pick your team.
   `DEVELOPMENT_TEAM` is intentionally left blank in the project file.
3. Build and run on a **real device** (see the note below).

Deployment target is iOS 16.0.

### Two things that will bite you

**The Simulator never reports a Wi-Fi network.** `NEHotspotNetwork.fetchCurrent`
always returns `nil` there, so the Wi-Fi Network card shows its empty state. The
addresses, router, and connection cards work fine in the Simulator. Run on
hardware to see the SSID.

**Reading the SSID needs two things from Apple.** The app must be signed with
the *Access WiFi Information* capability (already declared in
`WiFiInfo/WiFiInfo.entitlements`, but your provisioning profile has to carry it
too — Xcode adds it automatically when you enable the capability with a real
team selected), and the user must grant When-In-Use location access. The app
never asks for a position; location is purely the gate iOS puts in front of the
network name. If it's denied, the app says so and keeps showing everything else.

Signal strength comes from `NEHotspotNetwork.signalStrength`, which Apple only
populates for `NEHotspotHelper` apps. For a normal app it reads 0, so the row is
hidden rather than showing a fake "0%".

## Layout

```
WiFiInfo/
├── WiFiInfoApp.swift              app entry point
├── Models/WiFiModels.swift        value types + IPv4 math (netmask → CIDR)
├── Services/
│   ├── WiFiInfoProvider.swift     NEHotspotNetwork → WiFiNetwork
│   ├── NetworkInterfaceReader.swift  getifaddrs + default-route parsing
│   ├── PathMonitor.swift          NWPathMonitor as an AsyncStream
│   ├── LocationAuthorization.swift   CLLocationManager wrapper
│   └── PublicIPService.swift      one opt-in HTTPS call
├── ViewModels/WiFiViewModel.swift main-actor state for the UI
└── Views/
    ├── ContentView.swift          the screen
    └── InfoCard.swift             card + row components
```

The routing-table walk in `NetworkInterfaceReader.defaultGatewayIPv4()` is the
only gnarly part: it asks `sysctl` for `NET_RT_FLAGS`/`RTF_GATEWAY`, then steps
through the returned `rt_msghdr` messages and the `sockaddr`s packed behind each
one (padded to 4-byte boundaries) looking for the route whose destination is
`0.0.0.0`. Its gateway is your router.

## Privacy

Nothing is collected, stored, or transmitted. The single outbound request is the
public-IP lookup, and it only happens when you tap the button.
