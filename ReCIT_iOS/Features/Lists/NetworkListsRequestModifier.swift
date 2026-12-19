//
//  NetworkListsRequestModifier.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

/// Scrolls the Lists tab to « Dans mon réseau » when `TabRouter` asks for it: « Tout voir » of
/// Activité's Listes récentes. A request the tab consumes, so it waits for the list to be built.
struct NetworkListsRequestModifier: ViewModifier {
    /// The first row of « Dans mon réseau », or `nil` when the section is empty.
    let firstNetworkRow: PersistentIdentifier?

    @Environment(TabRouter.self) private var router: TabRouter

    func body(content: Content) -> some View {
        ScrollViewReader { proxy in
            content
                .onAppear { scroll(proxy) }
                .onChange(of: router.wantsNetworkLists) { scroll(proxy) }
        }
    }

    private func scroll(_ proxy: ScrollViewProxy) {
        guard router.consumeNetworkListsRequest(), let firstNetworkRow else { return }
        withAnimation {
            proxy.scrollTo(firstNetworkRow, anchor: .top)
        }
    }
}
