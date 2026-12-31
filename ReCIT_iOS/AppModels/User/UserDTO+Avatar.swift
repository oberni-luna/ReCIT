//
//  UserDTO+Avatar.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension UserDTO {
    /// `picture` goes through the rule `APIService.absoluteImageUrl` applies to every other image
    /// (`AbsoluteImageURL`): an `/img/...` path is put after `baseUrl`, an absolute url is kept.
    /// It used to be glued after `baseUrl` whatever its shape. An empty `picture` is no picture,
    /// so the avatar falls back to initials instead of fetching the bare base url.
    /// - Parameter baseUrl: inventaire.io's address.
    /// - Returns: The address of the reader's photo, or `nil` without one.
    func avatarURL(baseUrl: String) -> String? {
        AbsoluteImageURL.resolve(picture.flatMap { $0.isEmpty ? nil : $0 }, baseUrl: baseUrl)
    }
}
