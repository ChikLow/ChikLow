import SwiftUI

@main
struct WiFiInfoApp: App {
    @StateObject private var viewModel = WiFiViewModel()

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(viewModel)
        }
    }
}
