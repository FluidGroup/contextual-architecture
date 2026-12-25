import SwiftUI

public struct ChecklistRow: View {
  let title: String
  let completed: Bool

  public init(title: String, completed: Bool) {
    self.title = title
    self.completed = completed
  }

  public var body: some View {
    Label {
      Text(title).strikethrough(completed)
    } icon: {
      Image(systemName: completed ? "checkmark.circle.fill" : "circle")
        .foregroundStyle(completed ? Color.accentColor : .secondary)
    }
    .frame(maxWidth: .infinity, minHeight: 44, alignment: .leading)
    .contentShape(Rectangle())
    .accessibilityElement(children: .ignore)
    .accessibilityLabel(title)
    .accessibilityValue(completed ? "Completed" : "Open")
  }
}
