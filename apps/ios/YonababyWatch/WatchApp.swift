import SwiftUI

@main
struct YonababyWatchApp: App {
    @State private var model = WatchModel()

    var body: some Scene {
        WindowGroup {
            WatchRoot(model: model)
                .background(WatchColor.canvas.ignoresSafeArea())
                .preferredColorScheme(.dark)
                .task { model.activate() }
        }
    }
}
