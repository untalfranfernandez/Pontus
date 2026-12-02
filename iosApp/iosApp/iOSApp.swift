import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        let prefix = "--vendor="
        let vendor = ProcessInfo.processInfo.arguments
            .first { $0.hasPrefix(prefix) }
            .map { String($0.dropFirst(prefix.count)) }
        AppModuleKt.doInitKoinOnce(vendor: vendor)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
