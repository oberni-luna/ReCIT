//
//  AsyncButton.swift
//  ReCIT_iOS
//
//  Created by Olivier Berni on 21/08/2025.
//
import SwiftUI

struct AsyncButton<Label: View>: View {
    var action: () async -> Void
    var actionOptions = Set(ActionOption.allCases)
    /// Whether the action is already under way without this button having been touched.
    var isRunning: Bool = false
    @ViewBuilder var label: () -> Label

    @State private var isDisabled = false
    @State private var showProgressView = false

    var body: some View {
        Button(
            action: {
                if actionOptions.contains(.disableButton) {
                    isDisabled = true
                }

                Task {
                    var progressViewTask: Task<Void, Error>?

                    if actionOptions.contains(.showProgressView) {
                        progressViewTask = Task {
                            try await Task.sleep(for: .milliseconds(150))
                            showProgressView = true
                        }
                    }

                    await action()
                    progressViewTask?.cancel()

                    isDisabled = false
                    showProgressView = false
                }
            },
            label: {
                ZStack {
                    label().opacity(showProgressView || isRunning ? 0 : 1)

                    if showProgressView || isRunning {
                        ProgressView()
                    }
                }
            }
        )
        .disabled(isDisabled || isRunning)
    }
}

extension AsyncButton {
    enum ActionOption: CaseIterable {
        case disableButton
        case showProgressView
    }
}
