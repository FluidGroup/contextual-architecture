import ContextStarterUI
import StorybookKit
import SwiftUI

@main
struct CatalogApp: App {
  private let store = BookStore(book: Book(title: "ContextStarter UI") {
    BookPage(title: "Checklist") { ChecklistExamples() }
  })

  var body: some Scene {
    WindowGroup {
      StorybookDisplayRootView(bookStore: store)
    }
  }
}

private struct ChecklistExamples: View {
  var body: some View {
    List {
      ChecklistRow(title: "Read a chapter", completed: false)
      ChecklistRow(title: "Take a walk", completed: true)
    }
  }
}

#Preview("Checklist") { ChecklistExamples() }
