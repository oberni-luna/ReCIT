//
//  View+networkActionStyle.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/12/2026.
//

import SwiftUI

extension View {
    /// Tinted `action300`: the look of an action row at the foot of Réseau's Ami·es and Groupes —
    /// « Chercher un·e ami·e », « Inviter un·e ami·e », « Rejoindre un groupe », « Créer un groupe ».
    func networkActionStyle() -> some View {
        textStyle(.action300)
            .foregroundStyle(.foregroundTinted)
    }
}
