import SwiftUI
import UIKit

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
    @AppStorage("eria.favoriteSymbols") private var favoriteSymbolsRaw = ""
    @State private var searchText = ""
    @State private var showFavoritesOnly = false
    @State private var copiedSymbol: String?

    private var favorites: Set<String> {
        Set(favoriteSymbolsRaw.split(separator: "|").map(String.init))
    }

    private var visibleSymbols: [String] {
        symbols.filter { symbol in
            (!showFavoritesOnly || favorites.contains(symbol)) &&
            (searchText.isEmpty || symbol.localizedStandardContains(searchText))
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    VStack(alignment: .leading, spacing: 8) {
                        Text("ERIA").font(.system(size: 36, weight: .bold, design: .rounded))
                        Text("A considered space for expression, language, and creation.")
                            .font(.title3).foregroundStyle(.secondary)
                        Label("Tap a symbol to copy it. Save favorites for quick access.", systemImage: "hand.tap")
                            .font(.footnote.weight(.medium))
                            .foregroundStyle(.secondary)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(20)
                    .background(.indigo.opacity(0.10), in: RoundedRectangle(cornerRadius: 22))

                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Label("Symbol studio", systemImage: "square.grid.3x3")
                                .font(.headline)
                            Spacer()
                            Button(showFavoritesOnly ? "All symbols" : "Favorites") {
                                showFavoritesOnly.toggle()
                            }
                            .font(.subheadline.weight(.semibold))
                        }
                        TextField("Search symbols", text: $searchText)
                            .textFieldStyle(.roundedBorder)
                            .accessibilityLabel("Search symbols")
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 10) {
                            ForEach(visibleSymbols, id: \.self) { symbol in
                                VStack(spacing: 5) {
                                    Button {
                                        UIPasteboard.general.string = symbol
                                        copiedSymbol = symbol
                                    } label: {
                                        Text(symbol)
                                            .font(.system(size: 27))
                                            .frame(maxWidth: .infinity, minHeight: 48)
                                            .contentShape(Rectangle())
                                    }
                                    .buttonStyle(.plain)
                                    .accessibilityLabel("Copy symbol \(symbol)")
                                    Button {
                                        toggleFavorite(symbol)
                                    } label: {
                                        Label(favorites.contains(symbol) ? "Saved" : "Save",
                                              systemImage: favorites.contains(symbol) ? "star.fill" : "star")
                                            .font(.caption2)
                                            .foregroundStyle(favorites.contains(symbol) ? .yellow : .secondary)
                                    }
                                    .buttonStyle(.plain)
                                }
                                .padding(8)
                                .background(.secondary.opacity(0.10), in: RoundedRectangle(cornerRadius: 12))
                            }
                        }
                        if let copiedSymbol {
                            Label("Copied \(copiedSymbol) to clipboard", systemImage: "checkmark.circle.fill")
                                .font(.footnote.weight(.medium))
                                .foregroundStyle(.green)
                        }
                        if visibleSymbols.isEmpty {
                            VStack(spacing: 8) {
                                Image(systemName: "magnifyingglass")
                                    .font(.title2)
                                    .foregroundStyle(.secondary)
                                Text("No symbols found").font(.headline)
                                Text("Try another search or switch back to all symbols.")
                                    .font(.footnote).foregroundStyle(.secondary)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 18)
                        }
                    }
                    .padding(18)
                    .background(.background, in: RoundedRectangle(cornerRadius: 20))
                    .overlay(RoundedRectangle(cornerRadius: 20).stroke(.primary.opacity(0.08)))

                    Label("Designed to work without keyboard Full Access", systemImage: "lock.shield")
                        .font(.subheadline.weight(.medium))
                        .foregroundStyle(.secondary)
                }
                .padding()
            }
            .navigationTitle("Your workspace")
        }
    }

    private func toggleFavorite(_ symbol: String) {
        var updated = favorites
        if updated.contains(symbol) { updated.remove(symbol) }
        else { updated.insert(symbol) }
        favoriteSymbolsRaw = updated.sorted().joined(separator: "|")
    }
}

private struct OrchidGuideView: View {
    private let steps = [
        "Open Settings on your iPhone.",
        "Go to General → Keyboard → Keyboards.",
        "Tap Add New Keyboard and choose ORCHID.",
        "In a text field, switch keyboards using the globe key."
    ]
    @State private var completedSteps: Set<Int> = []

    var body: some View {
        NavigationStack {
            List {
                Section {
                    VStack(alignment: .leading, spacing: 8) {
                        HStack {
                            Text("Setup progress").font(.headline)
                            Spacer()
                            Text("\(completedSteps.count) of \(steps.count)")
                                .font(.subheadline.monospacedDigit())
                                .foregroundStyle(.secondary)
                        }
                        ProgressView(value: Double(completedSteps.count), total: Double(steps.count))
                    }
                    .padding(.vertical, 5)
                }
                Section("Enable ORCHID") {
                    ForEach(Array(steps.enumerated()), id: \.offset) { index, step in
                        Button {
                            if completedSteps.contains(index) { completedSteps.remove(index) }
                            else { completedSteps.insert(index) }
                        } label: {
                            HStack(alignment: .top, spacing: 12) {
                                Image(systemName: completedSteps.contains(index) ? "checkmark.circle.fill" : "circle")
                                    .foregroundStyle(completedSteps.contains(index) ? .green : .secondary)
                                Text(step)
                                    .foregroundStyle(.primary)
                                    .strikethrough(completedSteps.contains(index))
                            }
                            .padding(.vertical, 5)
                        }
                        .buttonStyle(.plain)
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
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button("Reset") { completedSteps.removeAll() }
                        .disabled(completedSteps.isEmpty)
                }
            }
        }
    }
}

private struct PrivacyView: View {
    @State private var showDataDetails = false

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
                    Button {
                        showDataDetails.toggle()
                    } label: {
                        Label(showDataDetails ? "Hide implementation notes" : "Show implementation notes",
                              systemImage: "info.circle")
                    }
                    if showDataDetails {
                        Text("The symbol studio stores favorite symbol choices locally using app preferences. Clipboard access occurs only when you tap a symbol-copy button. The keyboard extension inserts the selected symbol through the system text-input proxy.")
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                }
                Section {
                    Text("These statements describe the current implementation, not a guarantee about future versions or other installed keyboards.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Privacy & safety")
        }
    }
}
