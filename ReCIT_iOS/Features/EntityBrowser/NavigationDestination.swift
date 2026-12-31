//
//  EntityDestination.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 23/01/2026.
//

import Foundation
import SwiftUI
import SwiftData

enum NavigationDestination: Equatable, Hashable, Identifiable {
    case author(uri: String)
    case work(uri: String)
    /// One book. `senderUsername` is who sent the Ex-libris link it is opened by, when the link
    /// names them: true of this opening only, and `nil` for every other way in.
    case book(anchor: BookAnchor, senderUsername: String? = nil)
    case user(user: User)
    case transaction(transaction: UserTransaction)
    case allTransactions
    /// One list, by id. `focusURI` is the element it opens on, when pushed from a book screen's
    /// « Dans les listes »; `nil` opens it on its first element.
    case entityList(id: String, focusURI: String? = nil)
    case shelf(id: String)
    /// Every copy on this device that answers a search — mine and my friends' — uncapped.
    /// Where « Tout voir » leads from the merged search's local section (issue 0075). The
    /// query is the whole payload: the search field stays on the screen below, so the
    /// destination has to carry what it answers.
    /// `kind` names the section whose « Tout voir » pushed it: books, lists, friends or groups.
    case localSearchResults(query: String, kind: LocalSearchKind)
    /// Every book my friends have, most recent first. Where « Tout voir » leads from the
    /// Recherche tab's « Chez mes amis » (PRD 0020); it carries nothing.
    case friendsLatestBooks
    /// Looking a reader up by name on inventaire.io, to ask them into my network. Pushed from
    /// the Profil's « Réseau » section; it carries nothing, the query lives in the screen.
    case addFriends
    /// Both directions of the waiting: invitations received, and requests sent. Pushed from
    /// the Profil's « Invitations » section, which shows the received ones inline.
    case invitations
    /// The screen that says what deleting the account costs, before the alert that does it.
    /// Pushed from the Profil's last row; it reads the signed-in user off `UserModel`, so the
    /// case carries nothing.
    case deleteAccount
    /// « Modifier le profil », pushed from the Profil for the account signed in.
    case editProfile(user: User)
    /// « Compte et connexion », and the two screens it pushes.
    case accountSettings
    case changeEmail
    case changePassword
    /// « Notifications par e-mail ».
    case notificationSettings
    /// What inventaire.io is, and the app's place on it. Pushed from the Profil's
    /// « À propos d'inventaire.io » row; it carries nothing.
    case aboutInventaire
    /// One group of readers, by id — mine, or one found by name. The screen reads it afresh
    /// on arrival, so the id is the whole payload (PRD 0016).
    case group(id: String)
    /// Looking a group up by name. Pushed from Réseau › Groupes.
    case findGroups
    /// Everyone in a group, by role; an admin's menu on each member.
    case groupMembers(id: String)
    /// My friends, to invite into a group.
    case inviteToGroup(id: String)
    /// The duplicates « Éditions » found among a work's editions, one at a time. Pushed from the
    /// banner's « Les comparer »; the screen reads the work by uri and finds the pairs again
    /// (PRD 0028), among the editions in `language` — the one « Éditions » was showing.
    case editionDuplicates(workUri: String, language: EditionLanguageFilter)
    var id: String {
        switch self {
        case .author(let uri):
            return "author:\(uri)"
        case .work(let uri):
            return "work:\(uri)"
        case let .book(anchor, senderUsername):
            return senderUsername.map { "book:\(anchor.stableId):from:\($0)" } ?? "book:\(anchor.stableId)"
        case .user(let user):
            return "user:\(user._id)"
        case .transaction(let transaction):
            return "transaction:\(transaction._id)"
        case .allTransactions:
            return "allTransactions"
        case let .entityList(id, focusURI):
            return focusURI.map { "entityList:\(id):\($0)" } ?? "entityList:\(id)"
        case .shelf(let id):
            return "shelf:\(id)"
        case let .localSearchResults(query, kind):
            return "localSearchResults:\(kind.rawValue):\(query)"
        case .friendsLatestBooks:
            return "friendsLatestBooks"
        case .addFriends:
            return "addFriends"
        case .invitations:
            return "invitations"
        case .deleteAccount:
            return "deleteAccount"
        case .editProfile(let user):
            return "editProfile-\(user._id)"
        case .accountSettings:
            return "accountSettings"
        case .changeEmail:
            return "changeEmail"
        case .changePassword:
            return "changePassword"
        case .notificationSettings:
            return "notificationSettings"
        case .aboutInventaire:
            return "aboutInventaire"
        case .group(let id):
            return "group:\(id)"
        case .findGroups:
            return "findGroups"
        case .groupMembers(let id):
            return "groupMembers:\(id)"
        case .inviteToGroup(let id):
            return "inviteToGroup:\(id)"
        case .editionDuplicates(let workUri, let language):
            return "editionDuplicates:\(workUri):\(language.id)"
        }
    }

    // Equatable / Hashable are defined on `id` rather than synthesized. Several
    // cases carry SwiftData `@Model` payloads whose synthesized conformance does
    // not compose cleanly into this enum under strict concurrency. `id` is the
    // navigation identity, so this is also the correct notion of equality.
    static func == (lhs: NavigationDestination, rhs: NavigationDestination) -> Bool {
        lhs.id == rhs.id
    }

    func hash(into hasher: inout Hasher) {
        hasher.combine(id)
    }

    static func destinationForSearchResult(_ result: SearchResult) -> NavigationDestination? {
        switch result.type {
        case .works:
            // The server answered with a work because `/api/search` cannot return
            // editions — but a work is not a book, and asking which of its 66 editions
            // the user meant is a question they have no way to answer. So the tap goes
            // to the book screen, which picks the edition itself (ADR 0002, Move 3).
            // `.work` stays what « Autres éditions », the lists and the author screen
            // push; this is the one site that changed.
            return .book(
                anchor: .bestEditionOfWork(
                    uri: result.uri,
                    title: result.title,
                    imageUrl: result.imageUrl
                )
            )
        case .editions:
            // The edition an ISBN named: the very book, nothing left to pick.
            return .book(anchor: .edition(uri: result.uri))
        case .humans:
            return .author(uri: result.uri)
        case .inventoryItem:
            if let item = result.localItem {
                return .book(anchor: .item(item))
            } else {
                return nil
            }
        default:
            return nil
        }
    }
}

extension NavigationDestination {
    @ViewBuilder
    func viewForDestination(_ path: Binding<NavigationPath>) -> some View {
      switch self {
      case .author(let uri):
          AuthorDetailView(authorUri: uri, path: path)
      case .work(let uri):
          WorkEditionGatewayView(workUri: uri, path: path)
      case let .book(anchor, senderUsername):
          BookDetailView(anchor: anchor, senderUsername: senderUsername, path: path)
      case .user(let user):
          UserDetailView(user: user, path: path)
      case .transaction(let transaction):
          TransactionDetailView(transaction: transaction, path: path)
      case .allTransactions:
          AllTransactionsView()
      case let .entityList(id, focusURI):
          EntityListDetail(listId: id, focusURI: focusURI, path: path)
      case .shelf(let id):
          ShelfDetailView(shelfId: id, path: path)
      case let .localSearchResults(query, kind):
          SearchAllMatchesView(query: query, kind: kind)
      case .friendsLatestBooks:
          FriendsLatestBooksView()
      case .addFriends:
          ReaderSearchView(path: path)
      case .invitations:
          InvitationsView(path: path)
      case .deleteAccount:
          DeleteAccountView()
      case .editProfile(let user):
          EditProfileView(user: user)
      case .accountSettings:
          AccountSettingsView()
      case .changeEmail:
          ChangeEmailView()
      case .changePassword:
          ChangePasswordView()
      case .notificationSettings:
          NotificationSettingsView()
      case .aboutInventaire:
          AboutInventaireView()
      case .group(let id):
          GroupDetailView(groupId: id, path: path)
      case .findGroups:
          FindGroupsView(path: path)
      case .groupMembers(let id):
          GroupMembersView(groupId: id, path: path)
      case .inviteToGroup(let id):
          InviteToGroupView(groupId: id)
      case .editionDuplicates(let workUri, let language):
          EditionDuplicatesReview(workUri: workUri, language: language)
      }
    }
}
