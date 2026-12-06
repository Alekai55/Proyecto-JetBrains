import SwiftUI
import FirebaseCore

@main
struct iOSApp: App {
    init() {
        // Sin GoogleService-Info.plist la app arranca en modo demostración.
        if Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil {
            FirebaseApp.configure()
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
