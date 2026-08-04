import SwiftUI
import UIKit

/// A titled group of rows, styled like an inset grouped section.
struct InfoCard<Content: View>: View {
    let title: String
    let systemImage: String
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label(title, systemImage: systemImage)
                .font(.headline)
                .foregroundStyle(.primary)

            VStack(alignment: .leading, spacing: 0) {
                content
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding()
        .background(Color(.secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

/// One label/value pair. Copyable rows put their value on the pasteboard on tap.
struct InfoRow: View {
    let label: String
    let value: String
    var isCopyable: Bool = false
    var isLast: Bool = false

    @State private var didCopy = false

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .firstTextBaseline, spacing: 12) {
                Text(label)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)

                Spacer(minLength: 8)

                Text(didCopy ? "Copied" : value)
                    .font(.subheadline.monospaced())
                    .foregroundStyle(didCopy ? Color.green : .primary)
                    .multilineTextAlignment(.trailing)
                    .textSelection(.enabled)
            }
            .padding(.vertical, 8)
            .contentShape(Rectangle())
            .onTapGesture { copy() }

            if !isLast {
                Divider()
            }
        }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("\(label): \(value)")
    }

    private func copy() {
        guard isCopyable, !didCopy else { return }
        UIPasteboard.general.string = value
        withAnimation { didCopy = true }
        Task {
            try? await Task.sleep(nanoseconds: 1_200_000_000)
            withAnimation { didCopy = false }
        }
    }
}

struct EmptyStateRow: View {
    let text: String

    var body: some View {
        Text(text)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.vertical, 4)
    }
}
