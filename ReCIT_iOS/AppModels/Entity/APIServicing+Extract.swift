//
//  APIServicing+Extract.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation

extension APIServicing {
    /// The summary in the phone's language (`ContentLanguage`), French otherwise, as the app
    /// always read. For each language, the summary property first, then the Wikipedia article.
    /// - Parameter uri: The edition, work or author the summary is about.
    /// - Returns: The summary, or `nil` when there is none in either language or no answer came.
    func extract(forUri uri: String) async -> ExtractDTO? {
        let languages: [String] = [ContentLanguage.preferred, "fr"].reduce(into: []) { languages, language in
            if languages.contains(language) == false { languages.append(language) }
        }
        let endpoint: String = "/api/data/summaries?uri=\(uri)&langs=\(languages.joined(separator: "|"))&refresh=false"
        guard let summariesDTO: SummariesDTO = try? await fetchData(fromEndpoint: endpoint) else {
            return nil
        }

        for language in languages {
            if let summary: SummaryDTO = summariesDTO.summaries.first(where: {
                $0.key == WikidataProperty.summary.rawValue && $0.lang == language
            }) {
                return .init(extract: summary.text ?? "", url: summary.link)
            } else if let summary: SummaryDTO = summariesDTO.summaries.first(where: { $0.key == "\(language)wiki" }) {
                guard let sitelink: SitelinkDTO = summary.sitelink else { continue }
                if let extract: ExtractDTO = try? await fetchData(
                    fromEndpoint: "/api/data/wp-extract?lang=\(language)&title=\(sitelink.title)"
                ) {
                    return extract
                }
            }
        }

        return nil
    }
}
