import SwiftUI

@main
struct YonababyWatchApp: App {
    @State private var model = WatchModel()

    var body: some Scene {
        WindowGroup {
            WatchRoot(model: model)
                .task { model.activate() }
        }
    }
}
