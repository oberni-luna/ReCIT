//
//  View+NetworkListsRequest.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 18/12/2026.
//

import SwiftData
import SwiftUI

extension View {
    /// Scrolls to `firstNetworkRow` when `TabRouter` asks for « Dans mon réseau ».
    func scrollsToNetworkListsOnRequest(_ firstNetworkRow: PersistentIdentifier?) -> some View {
        modifier(NetworkListsRequestModifier(firstNetworkRow: firstNetworkRow))
    }
}
