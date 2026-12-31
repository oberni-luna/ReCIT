//
//  EntityModel+Extracts.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 30/12/2026.
//

import Foundation
import SwiftData

extension EntityModel {
    func getOrFetchExtract(forUri uri: String, modelContext: ModelContext) async throws -> WpExtract? {
        if let extract = try getLocalExtract(modelContext: modelContext, uri: uri), !extract.content.isEmpty {
            return extract
        }

        // An extract already stored is never fetched again, so it stays in the language it came in.
        if let extractDto: ExtractDTO = await apiService.extract(forUri: uri) {
            let extract: WpExtract = .init(uri: uri, content: extractDto.extract, url: extractDto.url)
            modelContext.insert(extract)
            try modelContext.save()
            return extract
        }

        return nil
    }

    func getLocalExtract(modelContext: ModelContext, uri: String) throws -> WpExtract? {
        let predicate: Predicate<WpExtract> = #Predicate { object in
            object.uri == uri
        }
        let descriptor: FetchDescriptor<WpExtract> = .init(predicate: predicate)
        return try modelContext.fetch(descriptor).first
    }
}
