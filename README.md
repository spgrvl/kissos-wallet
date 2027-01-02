<p align="right"><b>English</b> · <a href="README.el.md">Ελληνικά</a></p>

![Kissos: see where your money goes, made for everyday life in Greece](fastlane/metadata/android/en-US/images/featureGraphic.png)

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

# Kissos

**Open-source Android expense tracker built for Greece, with AADE receipt scanning. Small amounts, steady growth.**

Kissos (κισσός, Greek for *ivy*) is a personal money manager forked from [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet). It keeps everything Ivy Wallet does well (accounts, categories, budgets, planned payments, loans, reports) and adds features for everyday life in Greece.

<a href="https://play.google.com/store/apps/details?id=com.spgrvl.kissos"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"></a>

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_overview.png" width="180" alt="All your expenses at a glance">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_receipt_scan.png" width="180" alt="Scan the receipt, skip the typing">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03_bank_notifications.png" width="180" alt="Paid by card? Add it in one tap">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_spending.png" width="180" alt="See where your money goes">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05_budgets.png" width="180" alt="Always know what's left to spend">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_planned_payments.png" width="180" alt="Never miss a bill again">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07_accounts.png" width="180" alt="Cards, cash, savings, all in one place">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08_privacy_dark.png" width="180" alt="Your data stays on your phone">
</p>

## Made for Greece

- **Scan Greek receipts.** Add an expense by scanning the QR code on a cash-register (ΦΗΜ) receipt, from the Add button, a home-screen widget, the Kissos icon (press and hold it), or by opening the receipt's link from your camera app. The amount is read offline, and the merchant, date and VAT are filled in from AADE. Receipts scanned offline, or not yet sent to AADE, are checked again in the background.
- **E-invoicing receipts too.** Receipts sent to myDATA are read from AADE when their QR code links there, and otherwise from the provider: Epsilon Digital, Impact, EntersoftOne, Fiscal Sign, Invoice Portal, SimplyCloud, Eskap, ILYDA, Primer, SBZ, Parochos, SoftOne, Prosvasis and iView. These need a connection when scanning, since their code holds no amount.
- **Merchant memory.** Remembers your name, category and account for each shop (by ΑΦΜ), so repeat scans take one tap. Manage them under *Settings → Advanced → Shops*.
- **Bank notifications.** Optional: when you pay by card, Kissos reads your bank app's notification and offers to add the payment, or adds it automatically with an Undo button. It works with Revolut, Magenta Pay, Eurobank, N26, Viva, Curve, Next, National Bank of Greece (charges), Piraeus (transfers) and Up Hellas (from its emails), reads only the apps you pick, and never counts the same payment twice.
- **In Greek.** The whole app is translated to Greek.

## Planned

- **Better statistics.** Spending trends, spending per merchant, and progress towards the yearly e-payment target.
- **Net worth.** Track investments, property and loans alongside your everyday accounts.

## Privacy

Your data stays on your device. Kissos has no accounts, ads or tracking of its own. Its only network calls are for exchange rates, the receipt lookups on AADE or the receipt's provider, and the in-app release notes from GitHub. The QR scanner is provided by Google (Google Play services), which receives diagnostic data from it. See the [privacy policy](PRIVACY.md) for the details.

## Moving from Ivy Wallet

Kissos installs alongside Ivy Wallet. To bring your data over, export a backup from Ivy Wallet and import it into Kissos.

## Building

- The latest stable [Android Studio](https://developer.android.com/studio)
- Gradle JDK 21 (*Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK*). JDK 24 or newer doesn't work with the project's Gradle version.

Open the project in Android Studio and run the `app` configuration. See the [developer guidelines](docs/Guidelines.md) for the architecture and conventions.

The Play Store listing (texts, screenshots and feature graphic, in Greek and English) lives in [`fastlane/metadata/android`](fastlane/metadata/android).

## Tech stack

- 100% [Kotlin](https://kotlinlang.org/) and [Jetpack Compose](https://developer.android.com/jetpack/compose), with [Material3](https://m3.material.io/)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) and [Flow](https://kotlinlang.org/docs/flow.html)
- [Hilt](https://dagger.dev/hilt/) (DI) and [ArrowKt](https://arrow-kt.io/)
- [Room](https://developer.android.com/training/data-storage/room) and [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) (local storage)
- [Ktor client](https://ktor.io/docs/getting-started-ktor-client.html) and [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization) (networking)
- [JUnit4](https://github.com/junit-team/junit4), [Kotest](https://kotest.io/) and [Paparazzi](https://github.com/cashapp/paparazzi) (testing)
- [Detekt](https://github.com/detekt/detekt), [Ktlint](https://github.com/pinterest/ktlint) and [Slack's compose-lints](https://slackhq.github.io/compose-lints/) (linting)
- [Gradle KTS](https://docs.gradle.org/current/userguide/kotlin_dsl.html) with convention plugins and version catalogs, and [GitHub Actions](https://docs.github.com/actions) (CI)

## Credits

Kissos is built on [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet), created by Ivy Apps and its contributors. The original project stopped being maintained on 5 November 2024 and invited forks under its license. Thank you to everyone who built it.

<a href="https://github.com/Ivy-Apps/ivy-wallet/graphs/contributors">
  <img alt="Ivy Wallet contributors" src="https://contrib.rocks/image?repo=Ivy-Apps/ivy-wallet" />
</a>

Special thanks to Stefan Ilijev, co-founder and designer of Ivy Wallet, who created the [Ivy design system](https://www.figma.com/file/kSwIa07jcHEHZXo6rzx7dn/Design-System?node-id=0%3A1&mode=dev), and to [Aditya](https://github.com/adx69) and [Shymom](https://github.com/SHYMOM) for their creative contributions.

The app's Contributors button opens this section.

## License

Kissos is free software under the [GNU General Public License v3.0](LICENSE), the same license as Ivy Wallet. It is provided "as is", without warranty of any kind.
