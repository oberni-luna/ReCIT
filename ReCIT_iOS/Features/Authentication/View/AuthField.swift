//
//  AuthField.swift
//  ReCIT_iOS
//
//  The labelled box of « Mot de passe oublié » : the label above, the input on
//  `backgroundSecondary` with a `.medium` radius and `.medium` padding.
//
//  The label is written here instead of coming from `withLabel(label:)`, which draws it in
//  `caption200`; this screen is drawn in `footnote200`. Changing the shared modifier would restyle
//  the other forms that consume it for a design that says nothing about them.
//
//  `contentType` is not optional and has no default: a parameter that can be forgotten is one that
//  will be, and it is what lets iOS offer what it already knows.
//
//  The box is pinned to the light appearance. The screen stands on the green of the account
//  screens, which are dark whatever the phone is set to, and the design asks for a sheet of white
//  paper on green. Not a hard-coded white: the token pair is the design, and pinning the mode is
//  how Figma states it too.
//

import SwiftUI

struct AuthField: View {
    let label: LocalizedStringKey
    let contentType: UITextContentType
    var keyboardType: UIKeyboardType = .default
    @Binding var text: String

    var body: some View {
        VStack(alignment: .leading, spacing: .xSmall) {
            Text(label)
                .textStyle(.footnote200)
                .foregroundStyle(.foregroundDefault)

            TextField("", text: $text)
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
                .textContentType(contentType)
                .keyboardType(keyboardType)
                .textStyle(.content300)
                .foregroundStyle(.foregroundDefault)
                .padding(.all, .medium)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(.backgroundSecondary)
                .clipShape(.rect(cornerRadius: DesignSystem.CornerRadius.medium.rawValue))
                .environment(\.colorScheme, .light)
        }
    }
}

#Preview {
    @Previewable @State var email: String = ""

    AuthField(
        label: "signup.email",
        contentType: .emailAddress,
        keyboardType: .emailAddress,
        text: $email
    )
    .padding(.all, .medium)
    .background(.backgroundTinted)
    .preferredColorScheme(.dark)
}
