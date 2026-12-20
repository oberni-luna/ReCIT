//
//  ListElementsPage.swift
//  ReCIT_iOS
//
//  A list's « Livres » page: the cover flow, the element facing the reader below it, and — in
//  place of the tab bar — the bar to add one more. One page of `ListCoverFlowScreen`'s pager, an
//  inset grouped list of its own (`DesignSystem.FormList`).
//
//  **It owns the comment's focus and the keyboard.** The page lives in a hosting controller of
//  its own, which a `@FocusState` held by the screen does not reach; so the focus, the keyboard's
//  frame, the keyboard's « OK » and the room left under the list while the comment is written are
//  here, and the screen is only told whether a comment is being written — to hold the pager still.
//  The add bar is here too, so it slides away with the page.
//
//  **The swap between two books is a cross-fade.** Every row that speaks of the selected book is
//  keyed on its uri (`ListCrossFade`) and replaced as a whole, under one short ease, while the
//  covers above follow the finger at every frame.
//
//  **A friend's list is read, not written**: no add bar, no « Mon commentaire », « Déplacer » or
//  « Retirer de la liste » — their comment, the day the element was added, and « Partager ».
//
//  **An empty list shows a painting** (#193) in place of the cover flow: on mine with the add
//  bar's own ways in as its buttons, the bar gone until the first element lands; on a friend's
//  with no button and a sentence naming them.
//

import SwiftUI
// The keyboard's frame, which the list keeps to itself.
import UIKit

struct ListElementsPage: View {
    /// The room left under the list while the comment is written, when the keyboard's own height
    /// is not known yet.
    private static let minimumKeyboardRoom: CGFloat = 320

    let list: EntityList
    let items: [EntityListItem]
    let isMine: Bool
    @Binding var selectedURI: String?
    /// Told whether the comment is being written, for the screen to hold its pager still.
    @Binding var isWritingComment: Bool
    /// The height of the tabs laid over the page, which it leaves room for.
    let tabsHeight: CGFloat
    let onScan: () -> Void
    let onSearch: () -> Void
    let onOpen: (String) -> Void
    let onRemove: (EntityListItem) -> Void
    let onOpenFriend: (User) -> Void
    let onRequest: (InventoryItem) -> Void
    private var highlightedURI: String?

    @FocusState private var isCommentFocused: Bool
    @AccessibilityFocusState private var isTitleFocused: Bool
    /// Bumped by every edit of the comment and by its focus: what makes the list follow the field
    /// as it grows (`ListKeyboardReveal`).
    @State private var commentEdits: Int = 0
    /// The top of the keyboard on screen, `.infinity` when it is down. Read from UIKit: the list
    /// keeps the keyboard to itself.
    @State private var keyboardTop: CGFloat = .infinity
    /// The keyboard's height, for the room left under the list while the comment is written.
    @State private var keyboardHeight: CGFloat = 0

    private var uris: [String] {
        items.map(\.uri)
    }

    private var selectedItem: EntityListItem? {
        items.first { $0.uri == selectedURI }
    }

    var body: some View {
        if list.isStillInTheStore {
            if items.isEmpty {
                emptyState
                    .listDetailTabsRoom(height: tabsHeight)
            } else {
                DesignSystem.FormList {
                    elementSections

                    // Room for the comment to rise into. What follows the comment — « Retirer de la liste »,
                    // and on a list of works « Où trouver ce livre ? » — can be shorter than the keyboard:
                    // the list then runs out of scroll, neither the caret nor `ListKeyboardReveal` can take
                    // the growing field any higher, and each new line goes under the keyboard. A
                    // transparent row as tall as the keyboard, while the comment is being written.
                    if isCommentFocused {
                        Section {
                            Color.clear
                                // At least a keyboard's worth even before its frame is known: a hardware
                                // keyboard first reports a sliver, and the room has to be there already.
                                .frame(height: max(keyboardHeight, Self.minimumKeyboardRoom))
                                .listRowBackground(Color.clear)
                                .listRowInsets(.init())
                        }
                    }
                }
                .listDetailTabsRoom(height: tabsHeight)
                .scrollDismissesKeyboard(.interactively)
                .formActionBar(isPresented: isMine && isCommentFocused == false) {
                    ListAddBar(
                        listType: list.type,
                        onScan: onScan,
                        onSearch: onSearch
                    )
                }
                .toolbar {
                    // The comment spans lines, so the return key starts a new one: this is the way to
                    // say the comment is done, and leaving the field is what writes it.
                    KeyboardOKButton {
                        isCommentFocused = false
                    }
                }
                .task {
                    for await notification in NotificationCenter.default.notifications(
                        named: UIResponder.keyboardWillShowNotification
                    ) {
                        let frame: CGRect? = notification.userInfo?[UIResponder.keyboardFrameEndUserInfoKey] as? CGRect
                        keyboardTop = frame?.minY ?? .infinity
                        keyboardHeight = frame?.height ?? 0
                    }
                }
                .task {
                    for await _ in NotificationCenter.default.notifications(
                        named: UIResponder.keyboardWillHideNotification
                    ) {
                        keyboardTop = .infinity
                    }
                }
                .onChange(of: highlightedURI) { _, uri in
                    if uri != nil {
                        isTitleFocused = true
                    }
                }
                .onChange(of: isCommentFocused) { _, focused in
                    if focused {
                        commentEdits += 1
                    }
                    isWritingComment = focused
                }
            }
        }
    }

    /// The cover flow, the selected element and what may be done with it.
    @ViewBuilder
    private var elementSections: some View {
        // The cover flow and the title, edge to edge on the screen's own ground: a row
        // dressed as a header. A real section header lays its horizontal scroll view out
        // before it has a width, and the strip came up empty.
        Section {
            VStack(spacing: .zero) {
                ListCoverFlowView(
                    uris: uris,
                    listType: list.type,
                    selectedURI: $selectedURI,
                    onOpen: onOpen
                )
                .highlighting(highlightedURI)

                if let selectedURI {
                    ListCrossFade(id: selectedURI) {
                        VStack(spacing: .xxSmall) {
                            ListSelectedTitle(uri: selectedURI, listType: list.type)

                            if let selectedItem {
                                addedLine(selectedItem)
                            }
                        }
                        .accessibilityElement(children: .combine)
                        .accessibilityFocused($isTitleFocused)
                    }
                    .padding(.horizontal, .medium)
                }
            }
            .listRowInsets(.init())
            .listRowBackground(Color.clear)
            .listRowSeparator(.hidden)
        }
        // Edge to edge from iOS 26, so the turned covers are not cut at the section's
        // margin; before it the section keeps the list's margins.
        .listSectionHorizontalMargins(0)

        if isMine {
            Section {
                if let selectedItem {
                    ListCrossFade(id: selectedItem.uri) {
                        ListCommentRow(
                            item: selectedItem,
                            listType: list.type,
                            isFocused: $isCommentFocused,
                            onEdit: { commentEdits += 1 }
                        )
                    }
                    .background {
                        ListKeyboardReveal(trigger: commentEdits, keyboardTop: keyboardTop)
                    }

                    // No way to the element's page here: the cover in front opens it.
                    ListMoveRow(
                        item: selectedItem,
                        list: list,
                        isCommentFocused: isCommentFocused
                    )

                    ListShareRow(item: selectedItem, list: list, isMine: isMine)
                }
            }

            if let selectedItem {
                Section {
                    Button("list.detail.remove", role: .destructive) {
                        onRemove(selectedItem)
                    }
                    .textStyle(.action300)
                    .foregroundStyle(.foregroundError)
                }
            }
        } else if let selectedItem {
            if selectedItem.comment.isEmpty == false {
                Section {
                    ListCrossFade(id: selectedItem.uri) {
                        ListReadOnlyCommentRow(comment: selectedItem.comment)
                    }
                }
            }

            Section {
                ListShareRow(item: selectedItem, list: list, isMine: isMine)
            }
        }

        if list.type == .work, let selectedURI {
            ListWhereToFindSection(
                workURI: selectedURI,
                onOpenFriend: onOpenFriend,
                onRequest: onRequest
            )
        }
    }

    /// What an empty list shows in place of the cover flow. On mine the buttons are the add bar's,
    /// scanning only on a list of works, as the bar.
    @ViewBuilder
    private var emptyState: some View {
        if isMine {
            PaintedEmptyStatePage(
                PaintedEmptyStateView(
                    .readingLady,
                    title: "list.empty",
                    message: "empty_state.list.message"
                )
                .primaryAction(
                    .init(
                        title: list.type == .author ? "list.detail.add.author" : "empty_state.action.search_book",
                        accessibilityIdentifier: AccessibilityID.emptySearch,
                        handler: onSearch
                    )
                )
                .secondaryAction(
                    list.type == .work
                        ? .init(
                            title: "empty_state.action.scan_book",
                            accessibilityIdentifier: AccessibilityID.emptyScan,
                            handler: onScan
                        )
                        : nil
                )
            )
        } else {
            ReadOnlyPaintedEmptyState(
                .readingLady,
                title: "list.empty",
                collection: .list,
                ownerId: list.creatorId
            )
        }
    }

    private func addedLine(_ item: EntityListItem) -> some View {
        Text("list.detail.added \(item.created.formatted(.dateTime.day().month(.wide).year()))")
            .textStyle(.footnote200)
            .foregroundStyle(.foregroundSecondary)
            .frame(maxWidth: .infinity)
    }
}

extension ListElementsPage {
    /// Rings the cover the list has just arrived on from a book screen, and moves VoiceOver to
    /// its title.
    func highlighting(_ uri: String?) -> Self {
        var copy: Self = self
        copy.highlightedURI = uri
        return copy
    }
}

private extension ListElementsPage {
    enum AccessibilityID {
        static let emptySearch: String = "e2e.list.empty.search"
        static let emptyScan: String = "e2e.list.empty.scan"
    }
}
