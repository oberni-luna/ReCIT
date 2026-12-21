//
//  DeepLinkShareLink.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 16/11/2026.
//

import SwiftUI

/// « Partager », as the system says it: the share sheet with the Ex-libris link to `link`, and
/// `subject` — the name of what it opens — as its subject and its preview's title. Nothing at
/// all when `link` cannot be built, so a screen never offers a link that would not open.
struct DeepLinkShareLink: View {
    private let link: DeepLink
    private let subject: String
    private var title: LocalizedStringResource?
    private var systemImage: String?

    init(
        _ link: DeepLink,
        subject: String
    ) {
        self.link = link
        self.subject = subject
    }

    var body: some View {
        if let url = link.url {
            if let title {
                ShareLink(
                    item: url,
                    subject: Text(subject),
                    preview: SharePreview(subject)
                ) {
                    if let systemImage {
                        Label {
                            Text(title)
                        } icon: {
                            Image(systemName: systemImage)
                        }
                    } else {
                        Text(title)
                    }
                }
            } else {
                ShareLink(
                    item: url,
                    subject: Text(subject),
                    preview: SharePreview(subject)
                )
            }
        }
    }
}

extension DeepLinkShareLink {
    /// `user`'s personal invite link, « Rejoins-moi sur Ex-libris » as its subject: the share
    /// behind « Inviter un·e ami·e » in Réseau's « + » and in « Ajouter des ami·es lecteur·ices ».
    static func invite(from user: User) -> Self {
        .init(
            .invite(username: user.username),
            subject: String(localized: "empty_state.friends.share.subject")
        )
    }

    /// The label, in place of the system's « Partager » and its glyph, for a share drawn as a
    /// button among others — with `systemImage` as its glyph when it sits in a menu.
    func title(
        _ title: LocalizedStringResource,
        systemImage: String? = nil
    ) -> Self {
        var copy: Self = self
        copy.title = title
        copy.systemImage = systemImage
        return copy
    }
}

#Preview {
    NavigationStack {
        Text(verbatim: "Le Petit Prince")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    DeepLinkShareLink(.entity(uri: "isbn:9782070612758"), subject: "Le Petit Prince")
                }
            }
    }
}
