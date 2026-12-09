---
issue: 176
status: to-close
wiki: [[features/0060-list-cover-flow]]
note: "quand je grossis un petit peu la typo, les boutons vont sur 2 lignes ici (barre « Ajouter un livre » d'une liste : Scanner / Rechercher), peux-tu limiter le libellé des boutons à 1 ligne ? Ellipsize à la fin"
created: 2026-12-08
---

## Context / Decisions

> quand je grossis un petit peu la typo, les boutons vont sur 2 lignes ici, peux-tu limiter le libellé des boutons à 1 ligne ? Ellipsize à la fin

- Seen on a list's add bar (`ListAddBar`): at a slightly larger Dynamic Type size, « Rechercher » wraps to « Recherche / r » next to « Scanner ».
- Scope: every large button, not just this bar. The fix lives in `LargeButtonStyle` (`DesignSystem/ButtonStyles/LargeButtonStyle.swift`), so all `.primary()`, `.secondary()` and `.destructive()` buttons (49 uses) get it.
- Label limited to one line, truncated at the tail (`…`).
- Dynamic Type is not capped: the text still grows, it just stops wrapping.

## Acceptance criteria

- List of works, add bar, text size two steps above default: « Scanner » and « Rechercher » each sit on one line; a label too long for its half ends with « … ».
- Default text size: the add bar looks as before.
- Any other large button (e.g. « Enregistrer » in a form's action bar) with a label longer than its width shows one line ending in « … », never two lines.

## Implementation

- `LargeButtonStyle.makeBody`: `.lineLimit(1)` + `.truncationMode(.tail)` on `configuration.label`, before the padding. Every `.primary()`, `.secondary()`, `.destructive()` button gets it.
- Dynamic Type not capped.
- No call site sets `lineLimit` / `fixedSize` / `multilineTextAlignment` on a large button: none changed. `ListAddBar` unchanged.
- Build: `** BUILD SUCCEEDED **` (ReCIT_iOS, iPhone 17, SwiftLint clean).

## Review

Round validation · LENSES: style ✓ · elegance ✓ · structure ✓ · correctness ✓

- 🟡 [correctness] `CreateBookPublishFooter.swift:30,42`: « Publier et ajouter à mes livres » and « Garder le brouillon et revenir » lose their end at large text sizes. Accepted by the user: the one-line rule applies to every large button.
- 54 large-button uses checked: none stacks two lines or sets `lineLimit` / `fixedSize` / `multilineTextAlignment`. VoiceOver still reads the full label.
- Autofix: nothing changed.

## Verification

manual validation — not run by agent

## Feedback
