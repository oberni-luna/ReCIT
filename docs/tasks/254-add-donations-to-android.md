---
issue: 254
status: to-close
wiki: [[account-and-profile]], [[android]], [[0034-profile-about-and-support]]
note: Android catch-up with iOS, asked by Olivier on 2027-01-02, to run unattended. Spec written by Claude from the iOS feature docs, without a question round.
created: 2027-01-02
---

## Context / Decisions

Port of iOS 0034's donations. The Profil opens on the night-green card « Un café pour Ex-libris ? »; its sheet shows the 50 / 50, the three amounts and « Donner ».
- Google Play Billing (`com.android.billingclient:billing-ktx`), consumable products with iOS's identifiers, `studio.lunabee.nouveaurecit.donation.{coffee,paperback,hardcover}`. Prices always from Google Play.
- The card shows only once Google Play has answered with the three products. They do not exist in the Play Console yet, and a phone without Google Play never has them: no dead button.
- A donation is consumed and thanked; a pending one says « Presque ! »; backing out says nothing. Purchases left unconsumed are consumed at the next launch.
- The cross, or a donation, puts the card away for good on this device.
- Small print names Google Play, not the App Store.

Rules shared by the sprint:
- iOS is the reference: behaviour and words come from the iOS feature doc and code, adapted to what Android already has. Android only, no iOS change.
- New strings go in their own new file, `values/strings_<area>.xml` (French) and `values-en/strings_<area>.xml` (English), never in an existing strings file: several tasks run in parallel.
- Not on Android, decided by Olivier on 2027-01-02: AI sorting and sorting tips, the press-and-hold of the étagères, the lens effect of the tabs, email invitations.
- Nothing may be written to inventaire.io while testing. No e2e run.

## Acceptance criteria

- Google Play without the products, or no Google Play → no card, no crash, no delay at launch.
- With a fake store in a test: three products → the card and the amounts; two → no card.
- Cross → the card does not come back after a restart.
- Unit tests: tiers, price without useless cents, outcomes, the rule that shows the card.

## Implementation

- `data/donation/` (`PlayDonationStore` behind an interface), `ui/support/`. New library, `com.android.billingclient:billing-ktx` 9.2.1; the merged manifest gains `com.android.vending.BILLING`.
- The three consumables do not exist in the Play Console: the card stays hidden until they do.
- Purchases left unconsumed are checked at every launch, off the main thread, 10 s at most. Prices are asked only when the Profil opens, and not once the card is put away.
- Titles are iOS's current ones, « Don en attente » and « Merci », not the « Presque ! » quoted in the criteria.
- Wording to confirm: Ex-libris's half pays « les comptes Apple et Google », where iOS names Apple's alone. And « Don en attente » is also what the sheet says when Google Play's failed and Google Play cannot be asked whether it took the donation: no sentence of its own exists for that.
- One flag for the cross and a donation, where iOS has two. After a failure, Google Play is asked what it holds before anything is said: a donation paid is thanked and consumed, and a product still held would not be sold again.
- Not tested: the real billing client, only compiled. No purchase was made. Nothing seen on screen, the products being absent.
- Build: `:app:assembleDebug :app:testDebugUnitTest :app:minifyReleaseWithR8 :e2e:assembleDebug` green, 1055 tests.

## Review

### Round `validation` — 2027-01-02

Five findings, all fixed:
- 🟠 [correctness] `DonationRepository`: a donation paid or pending was announced as failed → what Google Play holds is settled first, and « failed » is said only if the tier is not there; if Google Play cannot be asked, the donation is pending.
- 🟠 [correctness] `SupportViewModel`: closing and reopening the sheet allowed a second payment → the repository refuses a donation while one is under way; closing before Google Play's sheet opens calls it off, after, the purchase carries on and is consumed.
- 🟠 [correctness] `DonationPrice`: 4,99 € read « 5 € » in a region whose currency has no cents → the digits are those of the price's own currency.
- 🟡 [correctness] `PlayDonationStore`: an OK without a purchase left « Donner » spinning → Google Play is asked what it holds, then the donation ends.
- 🟡 [correctness] `SupportViewModel`: the Activity was held across a rotation → the sheet is got ready without one (`PurchaseSheet`), and the Activity on screen is asked for only to open it.

## Verification

Build and unit tests only. On screen: see the sprint test branch run.

## Feedback
