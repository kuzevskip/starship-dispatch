import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    init() {
        // Start Koin once, at launch (kmp-di-koin). Kotlin's initKoin is exported as doInitKoin.
        InitKoinKt.doInitKoin(config: nil)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
