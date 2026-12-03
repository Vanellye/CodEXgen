import SwiftUI
import UIKit

@main
struct LotusApp: App {
    var body: some Scene {
        WindowGroup { LotusHomeView() }
    }
}

private struct LotusEmoji: Identifiable {
    let symbol: String
    let name: String
    let category: String
    var id: String { symbol }
}

private enum LotusLibrary {
    static let items: [LotusEmoji] = [
        .init(symbol: "🌸", name: "Cherry blossom", category: "Nature"),
        .init(symbol: "🪷", name: "Lotus", category: "Nature"),
        .init(symbol: "🌿", name: "Herb", category: "Nature"),
        .init(symbol: "🌙", name: "Moon", category: "Nature"),
        .init(symbol: "☀️", name: "Sun", category: "Nature"),
        .init(symbol: "🌈", name: "Rainbow", category: "Nature"),
        .init(symbol: "🦋", name: "Butterfly", category: "Nature"),
        .init(symbol: "🍄", name: "Mushroom", category: "Nature"),
        .init(symbol: "💛", name: "Yellow heart", category: "Hearts"),
        .init(symbol: "💚", name: "Green heart", category: "Hearts"),
        .init(symbol: "💙", name: "Blue heart", category: "Hearts"),
        .init(symbol: "💜", name: "Purple heart", category: "Hearts"),
        .init(symbol: "💕", name: "Two hearts", category: "Hearts"),
        .init(symbol: "❤️", name: "Red heart", category: "Hearts"),
        .init(symbol: "🫶", name: "Heart hands", category: "Hearts"),
        .init(symbol: "✨", name: "Sparkles", category: "Magic"),
        .init(symbol: "🪄", name: "Magic wand", category: "Magic"),
        .init(symbol: "🔮", name: "Crystal ball", category: "Magic"),
        .init(symbol: "⭐️", name: "Star", category: "Magic"),
        .init(symbol: "🧿", name: "Nazar amulet", category: "Magic"),
        .init(symbol: "🪶", name: "Feather", category: "Magic"),
        .init(symbol: "🕊️", name: "Dove", category: "Magic"),
        .init(symbol: "😊", name: "Smiling face", category: "Faces"),
        .init(symbol: "🥹", name: "Holding back tears", category: "Faces"),
        .init(symbol: "😍", name: "Heart eyes", category: "Faces"),
        .init(symbol: "😎", name: "Cool", category: "Faces"),
        .init(symbol: "🤗", name: "Hug", category: "Faces"),
        .init(symbol: "🥳", name: "Party", category: "Faces"),
        .init(symbol: "🧘", name: "Meditation", category: "Calm"),
        .init(symbol: "🕯️", name: "Candle", category: "Calm"),
        .init(symbol: "🍵", name: "Tea", category: "Calm"),
        .init(symbol: "🌊", name: "Wave", category: "Calm"),
        .init(symbol: "🪷", name: "Lotus bloom", category: "Calm"),
        .init(symbol: "🫧", name: "Bubbles", category: "Calm")
    ]
    static let categories = ["All", "Nature", "Hearts", "Magic", "Faces", "Calm"]
}

private struct LotusHomeView: View {
    @AppStorage("lotus.favoriteSymbols") private var favoriteData = "[]"
    @State private var selectedCategory = "All"
    @State private var searchText = ""
    @State private var copiedSymbol: String?

    private var favorites: Set<String> {
        Set((try? JSONDecoder().decode([String].self, from: Data(favoriteData.utf8))) ?? [])
    }

    private var visibleItems: [LotusEmoji] {
        LotusLibrary.items.filter { item in
            (selectedCategory == "All" || item.category == selectedCategory)
            && (searchText.isEmpty || item.name.localizedCaseInsensitiveContains(searchText)
                || item.symbol.contains(searchText))
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    Text("LOTUS").font(.system(size: 34, weight: .bold, design: .rounded))
                    Text("A little garden of expression.")
                        .font(.subheadline).foregroundStyle(.secondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                HStack {
                    Image(systemName: "magnifyingglass").foregroundStyle(.secondary)
                    TextField("Find an emoji", text: $searchText)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }
                .padding(12)
                .background(.secondary.opacity(0.10), in: RoundedRectangle(cornerRadius: 14))

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(LotusLibrary.categories, id: \.self) { category in
                            Button(category) { selectedCategory = category }
                                .font(.subheadline.weight(.semibold))
                                .padding(.horizontal, 14).padding(.vertical, 9)
                                .background(selectedCategory == category ? Color.pink.opacity(0.18) : Color.secondary.opacity(0.10), in: Capsule())
                                .foregroundStyle(selectedCategory == category ? Color.pink : Color.primary)
                        }
                    }
                }

                HStack {
                    Label(selectedCategory == "All" ? "Emoji garden" : selectedCategory, systemImage: "leaf")
                        .font(.headline)
                    Spacer()
                    Text("\(visibleItems.count) symbols").font(.caption).foregroundStyle(.secondary)
                }

                ScrollView {
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 10), count: 4), spacing: 12) {
                        ForEach(visibleItems) { item in
                            VStack(spacing: 6) {
                                Button {
                                    UIPasteboard.general.string = item.symbol
                                    copiedSymbol = item.symbol
                                } label: {
                                    Text(item.symbol).font(.system(size: 34))
                                        .frame(maxWidth: .infinity, minHeight: 66)
                                        .background(.secondary.opacity(0.09), in: RoundedRectangle(cornerRadius: 16))
                                }
                                .buttonStyle(.plain)
                                HStack(spacing: 3) {
                                    Button {
                                        toggleFavorite(item.symbol)
                                    } label: {
                                        Image(systemName: favorites.contains(item.symbol) ? "heart.fill" : "heart")
                                            .foregroundStyle(favorites.contains(item.symbol) ? Color.pink : Color.secondary)
                                    }
                                    ShareLink(item: item.symbol) {
                                        Image(systemName: "square.and.arrow.up").foregroundStyle(.secondary)
                                    }
                                }
                                .font(.caption)
                            }
                        }
                    }
                    .padding(.bottom, 12)
                }

                if let copiedSymbol {
                    Text("Copied \(copiedSymbol) — ready to paste")
                        .font(.footnote.weight(.medium))
                        .foregroundStyle(.secondary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            .padding()
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .navigationBarTrailing) {
                    Button {
                        selectedCategory = "All"
                        searchText = ""
                    } label: { Image(systemName: "arrow.counterclockwise") }
                    .accessibilityLabel("Reset filters")
                }
            }
        }
        .tint(.pink)
    }

    private func toggleFavorite(_ symbol: String) {
        var next = favorites
        if next.contains(symbol) { next.remove(symbol) } else { next.insert(symbol) }
        let sorted = next.sorted()
        if let data = try? JSONEncoder().encode(sorted),
           let string = String(data: data, encoding: .utf8) {
            favoriteData = string
        }
    }
}
