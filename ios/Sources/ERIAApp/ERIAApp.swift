import SwiftUI

@main
struct ERIAApp: App {
    var body: some Scene {
        WindowGroup { ContentView() }
    }
}

struct ContentView: View {
    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 18) {
                Text("ERIA").font(.largeTitle.bold())
                Text("A governed workspace for expression, language, and creation.")
                    .font(.body).foregroundStyle(.secondary)
                Label("ORCHID Keyboard", systemImage: "keyboard").font(.headline)
                Text("Enable ORCHID in Settings → General → Keyboard → Keyboards → Add New Keyboard. Select ORCHID when typing.")
                    .font(.callout)
                Text("The keyboard extension is user-invoked. It does not collect or transmit typed content.")
                    .font(.footnote).foregroundStyle(.secondary)
                Spacer()
            }.padding().navigationTitle("ERIA")
        }
    }
}
