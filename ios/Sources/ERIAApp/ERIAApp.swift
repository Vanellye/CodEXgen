import SwiftUI

@main
struct ERIAApp: App {
    var body: some Scene {
        WindowGroup { ERIAHomeView() }
    }
}

private struct ERIAHomeView: View {
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            OverviewView()
                .tabItem { Label("Home", systemImage: "sparkles") }
                .tag(0)
            OrchidGuideView()
                .tabItem { Label("ORCHID", systemImage: "keyboard") }
                .tag(1)
            PrivacyView()
                .tabItem { Label("Privacy", systemImage: "hand.raised") }
                .tag(2)
        }
        .tint(.indigo)
    }
}

private struct OverviewView: View {
    private let symbols = ["✦", "⟡", "⌘", "∞", "△", "○", "□", "→", "←", "↑", "↓", "✓"]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("ERIA").font(.system(size: 36, weight: .bold, design: .rounded))
                        Text("A considered space for expression, language, and creation.")
                            .font(.title3).foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(20)
                    .background(.indigo.opacity(0.10), in: RoundedRectangle(cornerRadius: 22))

                    VStack(alignment: .leading, spacing: 12) {
                        Label("ORCHID symbol keyboard", systemImage: "keyboard")
                            .font(.headline)
                        Text("A compact, offline keyboard extension for inserting expressive symbols wherever iOS allows third-party keyboards.")
                            .foregroundStyle(.secondary)
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 10) {
                            ForEach(symbols, id: \.self) { symbol in
                                Text(symbol)
                                    .font(.system(size: 27))
                                    .frame(maxWidth: .infinity, minHeight: 54)
                                    .background(.secondary.opacity(0.10), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                    }
                    .padding(18)
                    .background(.background, in: RoundedRectangle(cornerRadius: 20))
                    .overlay(RoundedRectangle(cornerRadius: 20).stroke(.primary.opacity(0.08)))

                    Label("Designed to work without Full Access", systemImage: "lock.shield")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(.secondary)
                }
                .padding()
            }
            .navigationTitle("Your workspace")
        }
    }
}

private struct OrchidGuideView: View {
    private let steps = [
        "Open Settings on your iPhone.",
        "Go to General → Keyboard → Keyboards.",
        "Tap Add New Keyboard and choose ORCHID.",
        "In a text field, switch keyboards using the globe key."
    ]

    var body: some View {
        NavigationStack {
            List {
                Section("Enable ORCHID") {
                    ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                        HStack(alignment: .top, spacing: 12) {
                            Text("\(index + 1)")
                                .font(.caption.bold())
                                .foregroundStyle(.white)
                                .frame(width: 25, height: 25)
                                .background(.indigo, in: Circle())
                            Text(step)
                        }
                        .padding(.vertical, 5)
                    }
                }
                Section("Test checklist") {
                    Label("Insert several symbols", systemImage: "checkmark.circle")
                    Label("Switch back to the iOS keyboard", systemImage: "keyboard")
                    Label("Try portrait and landscape", systemImage: "rotate")
                    Label("Test in Notes and Messages", systemImage: "text.alignleft")
                }
                Section {
                    Text("iOS may restrict third-party keyboards in secure text fields and some system contexts. This is expected platform behavior.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("ORCHID setup")
        }
    }
}

private struct PrivacyView: View {
    var body: some View {
        NavigationStack {
            List {
                Section("Local-first design") {
                    Label("No keyboard Full Access requested", systemImage: "hand.raised.fill")
                    Label("No network transmission in the keyboard extension", systemImage: "wifi.slash")
                    Label("No typed-content collection implemented", systemImage: "text.magnifyingglass")
                }
                Section("What this means") {
                    Text("ORCHID inserts a symbol only after you tap its key. The current extension does not send keystrokes to a server or store typed content.")
                        .font(.body)
                    Text("These statements describe the current implementation, not a guarantee about future versions or other installed keyboards.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Privacy & safety")
        }
    }
}
