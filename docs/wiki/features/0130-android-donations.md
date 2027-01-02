# Donations to Ex-libris, on Android

Closed on 2027-01-02, task [#254](https://github.com/oberni-luna/ReCIT/issues/254),
PR [#269](https://github.com/oberni-luna/ReCIT/pull/269) onto `sprint/android-1-7`.
The Android port of the donations of iOS [0034](0034-profile-about-and-support.md), through Google Play. À propos and the
version came with [0041](0041-android-catches-up-with-ios.md).

**The card is hidden for now**: the three products do not exist in the Play Console yet.

## What it does

- **The Profil** opens on the night-green card « Un café pour Ex-libris ? ». It shows only once Google Play has answered
  with the three products. A phone without Google Play never sees it.
- **The sheet** shows the half that goes to inventaire.io, three amounts (« un café », « un poche », « un grand format »,
  the middle one chosen) and « Donner ». Prices always come from Google Play.
- **How it ends**: « Merci »; « Don en attente » when the payment waits for an approval; nothing when I back out; « Le don
  n'a pas abouti. » for a failure.
- **The cross, or a donation**, puts the card away for good on this device.

## Technical surface

- `data/donation/`: `DonationRepository` over the `DonationStore` interface, `PlayDonationStore` behind it. Screens in
  `ui/support/`. New library, `com.android.billingclient:billing-ktx` 9.2.1.
- `DonationTier` carries iOS's product identifiers, as consumables. `DonationPrice` drops useless cents, with the digits
  of the price's own currency.
- **Never paid twice.** The repository refuses a donation while one is under way. Closing the sheet calls a donation off
  only until Google Play's own sheet opens; after that, the purchase carries on.
- **Never called failed when it was paid.** After a failure, Google Play is asked what it holds. If it cannot be asked,
  the sheet says « Don en attente ».
- Purchases left unconsumed are consumed at the next launch, off the main thread, with 10 s at most to connect.
- One flag covers the cross and a donation (`SupportCardLedger`), where iOS has two.

## Tests

`DonationRepositoryTest` (19, with a fake store), `DonationPriceTest` (5), `DonationTierTest` (4), `SupportViewModelTest`
(3), `SupportSheetStateTest` (3). Build green with the minified release, 1055 tests at the end of the task.

## Not done, not verified

- **No purchase was ever made.** The real billing client is only compiled, and neither the card nor the sheet was seen on
  screen, since the products are absent.
- To do before it shows: create `studio.lunabee.nouveaurecit.donation.coffee`, `.paperback` and `.hardcover` in the Play
  Console.
- Wording to confirm: Ex-libris's half pays for « les comptes Apple et Google », where iOS names Apple's alone. « Don en
  attente » also covers the case where Google Play cannot be asked, which has no sentence of its own.
