---
issue: 176
status: todo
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

## Review

## Verification

## Feedback
