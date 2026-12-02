import UIKit

final class OrchidKeyboardViewController: UIInputViewController {
    private let symbols = ["✦", "⟡", "⌘", "∞", "△", "○", "□", "→", "←", "↑", "↓", "✓"]

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground
        let grid = UIStackView()
        grid.axis = .vertical
        grid.spacing = 8
        grid.distribution = .fillEqually
        for rowStart in stride(from: 0, to: symbols.count, by: 4) {
            let row = UIStackView()
            row.axis = .horizontal
            row.spacing = 8
            row.distribution = .fillEqually
            for symbol in symbols[rowStart..<min(rowStart + 4, symbols.count)] {
                let button = UIButton(type: .system)
                button.setTitle(symbol, for: .normal)
                button.titleLabel?.font = .systemFont(ofSize: 24)
                button.backgroundColor = .secondarySystemBackground
                button.layer.cornerRadius = 8
                button.addAction(UIAction { [weak self] _ in
                    self?.textDocumentProxy.insertText(symbol)
                }, for: .touchUpInside)
                row.addArrangedSubview(button)
            }
            grid.addArrangedSubview(row)
        }
        let next = UIButton(type: .system)
        next.setTitle("Next Keyboard", for: .normal)
        next.addTarget(self, action: #selector(handleInputModeList(from:with:)), for: .allTouchEvents)
        let root = UIStackView(arrangedSubviews: [grid, next])
        root.axis = .vertical
        root.spacing = 10
        root.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(root)
        NSLayoutConstraint.activate([
            root.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 8),
            root.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -8),
            root.topAnchor.constraint(equalTo: view.topAnchor, constant: 8),
            root.bottomAnchor.constraint(equalTo: view.bottomAnchor, constant: -8),
            view.heightAnchor.constraint(equalToConstant: 220)
        ])
    }
}
