<p align="right"><a href="README.md">English</a> · <b>Ελληνικά</b></p>

![Kissos: δες πού πάνε τα χρήματά σου, φτιαγμένο για την ελληνική καθημερινότητα](fastlane/metadata/android/el-GR/images/featureGraphic.png)

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)

# Kissos

**Εφαρμογή ανοιχτού κώδικα για Android για τα έξοδά σου, φτιαγμένη για την Ελλάδα, με σάρωση αποδείξεων από την ΑΑΔΕ. Μικρά ποσά, σταθερή ανάπτυξη.**

Το Kissos (κισσός) είναι μια εφαρμογή διαχείρισης προσωπικών οικονομικών, βασισμένη στο [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet). Κρατά ό,τι κάνει καλά το Ivy Wallet (λογαριασμούς, κατηγορίες, προϋπολογισμούς, προγραμματισμένες πληρωμές, δάνεια, αναφορές) και προσθέτει λειτουργίες για την ελληνική καθημερινότητα.

<a href="https://play.google.com/store/apps/details?id=com.spgrvl.kissos&hl=el"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/el_badge_web_generic.png" alt="Διαθέσιμο στο Google Play" height="80"></a>

<p align="center">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/01_overview.png" width="180" alt="Όλα τα έξοδά σου με μια ματιά">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/02_receipt_scan.png" width="180" alt="Σκάναρε το QR της απόδειξης και το έξοδο καταχωρείται">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/03_bank_notifications.png" width="180" alt="Πλήρωσες με κάρτα; Πρόσθεσε το έξοδο με ένα πάτημα">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/04_spending.png" width="180" alt="Δες πού πάνε τα χρήματά σου">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/05_budgets.png" width="180" alt="Βάλε όριο στα έξοδα και δες πόσα σου μένουν">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/06_planned_payments.png" width="180" alt="Δεν θα ξεχάσεις ξανά κανένα πάγιο">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/07_accounts.png" width="180" alt="Κάρτες και μετρητά σε ένα σημείο">
  <img src="fastlane/metadata/android/el-GR/images/phoneScreenshots/08_privacy_dark.png" width="180" alt="Τα δεδομένα σου μένουν στο κινητό σου">
</p>

## Φτιαγμένο για την Ελλάδα

- **Σάρωση ελληνικών αποδείξεων.** Πρόσθεσε ένα έξοδο σκανάροντας το QR μιας απόδειξης ταμειακής μηχανής (ΦΗΜ), από το κουμπί «Προσθήκη», ένα widget της αρχικής οθόνης, το εικονίδιο του Kissos (κράτησέ το πατημένο) ή ανοίγοντας τον σύνδεσμο της απόδειξης από την εφαρμογή κάμερας. Το ποσό διαβάζεται χωρίς σύνδεση, και το κατάστημα, η ημερομηνία και ο ΦΠΑ συμπληρώνονται από την ΑΑΔΕ. Αποδείξεις που σκανάρεις χωρίς σύνδεση, ή που δεν έχουν φτάσει ακόμα στην ΑΑΔΕ, ελέγχονται ξανά στο παρασκήνιο.
- **Και αποδείξεις ηλεκτρονικής τιμολόγησης.** Οι αποδείξεις που στέλνονται στο myDATA διαβάζονται από την ΑΑΔΕ όταν το QR τους οδηγεί εκεί, αλλιώς από τον πάροχο: Epsilon Digital, Impact, EntersoftOne, Fiscal Sign, Invoice Portal, SimplyCloud, Eskap, ILYDA, Primer, SBZ, Parochos, SoftOne, Prosvasis και iView. Αυτές χρειάζονται σύνδεση κατά τη σάρωση, αφού ο κωδικός τους δεν περιέχει το ποσό.
- **Μνήμη καταστημάτων.** Θυμάται το όνομα, την κατηγορία και τον λογαριασμό που διάλεξες για κάθε κατάστημα (με βάση το ΑΦΜ), οπότε την επόμενη φορά αρκεί ένα πάτημα. Τα διαχειρίζεσαι από *Ρυθμίσεις → Για προχωρημένους → Καταστήματα*.
- **Ειδοποιήσεις τράπεζας.** Προαιρετικά: όταν πληρώνεις με κάρτα, το Kissos διαβάζει την ειδοποίηση της εφαρμογής της τράπεζάς σου και σου προτείνει να προσθέσεις την πληρωμή, ή την προσθέτει αυτόματα με κουμπί Αναίρεσης. Λειτουργεί με Revolut, Magenta Pay, Eurobank, N26, Viva, Curve, Next, Εθνική (χρεώσεις), Πειραιώς (μεταφορές και εμβάσματα) και Up Hellas (από τα email της), διαβάζει μόνο τις εφαρμογές που επιλέγεις και δεν μετρά ποτέ την ίδια πληρωμή δύο φορές.
- **Στα ελληνικά.** Όλη η εφαρμογή είναι μεταφρασμένη στα ελληνικά.

## Σχεδιάζονται

- **Καλύτερα στατιστικά.** Τάσεις εξόδων, έξοδα ανά κατάστημα και πρόοδος προς το ετήσιο όριο ηλεκτρονικών πληρωμών.
- **Καθαρή περιουσία.** Επενδύσεις, ακίνητα και δάνεια μαζί με τους καθημερινούς σου λογαριασμούς.

## Απόρρητο

Τα δεδομένα σου μένουν στη συσκευή σου. Το Kissos δεν έχει εγγραφή, διαφημίσεις ή δική του παρακολούθηση. Συνδέεται στο διαδίκτυο μόνο για τις ισοτιμίες, για την αναζήτηση αποδείξεων στην ΑΑΔΕ ή στον πάροχο της απόδειξης, και για τις σημειώσεις έκδοσης από το GitHub. Τον σαρωτή QR τον παρέχει η Google (Google Play services), που λαμβάνει από αυτόν διαγνωστικά στοιχεία. Λεπτομέρειες στην [πολιτική απορρήτου](PRIVACY.md#πολιτική-απορρήτου-του-kissos).

## Μετάβαση από το Ivy Wallet

Το Kissos εγκαθίσταται δίπλα στο Ivy Wallet. Για να φέρεις τα δεδομένα σου, κάνε εξαγωγή αντιγράφου ασφαλείας από το Ivy Wallet και εισαγωγή του στο Kissos.

## Build

- Το πιο πρόσφατο σταθερό [Android Studio](https://developer.android.com/studio)
- Gradle JDK 21 (*Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK*). Το JDK 24 ή νεότερο δεν λειτουργεί με την έκδοση Gradle του project.

Άνοιξε το project στο Android Studio και τρέξε το configuration `app`. Δες τις [οδηγίες για developers](docs/Guidelines.md) (στα αγγλικά) για την αρχιτεκτονική και τις συμβάσεις.

Η σελίδα του Play Store (κείμενα, στιγμιότυπα και feature graphic, σε ελληνικά και αγγλικά) βρίσκεται στο [`fastlane/metadata/android`](fastlane/metadata/android).

## Τεχνολογίες

- 100% [Kotlin](https://kotlinlang.org/) και [Jetpack Compose](https://developer.android.com/jetpack/compose), με [Material3](https://m3.material.io/)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html) και [Flow](https://kotlinlang.org/docs/flow.html)
- [Hilt](https://dagger.dev/hilt/) (DI) και [ArrowKt](https://arrow-kt.io/)
- [Room](https://developer.android.com/training/data-storage/room) και [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) (τοπική αποθήκευση)
- [Ktor client](https://ktor.io/docs/getting-started-ktor-client.html) και [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization) (δικτύωση)
- [JUnit4](https://github.com/junit-team/junit4), [Kotest](https://kotest.io/) και [Paparazzi](https://github.com/cashapp/paparazzi) (tests)
- [Detekt](https://github.com/detekt/detekt), [Ktlint](https://github.com/pinterest/ktlint) και [Slack's compose-lints](https://slackhq.github.io/compose-lints/) (linting)
- [Gradle KTS](https://docs.gradle.org/current/userguide/kotlin_dsl.html) με convention plugins και version catalogs, και [GitHub Actions](https://docs.github.com/actions) (CI)

## Ευχαριστίες

Το Kissos βασίζεται στο [Ivy Wallet](https://github.com/Ivy-Apps/ivy-wallet), που δημιούργησαν η Ivy Apps και οι συνεισφέροντές του. Το αρχικό project σταμάτησε να συντηρείται στις 5 Νοεμβρίου 2024 και ενθάρρυνε forks με βάση την άδειά του. Ευχαριστούμε όλους όσοι το έφτιαξαν.

<a href="https://github.com/Ivy-Apps/ivy-wallet/graphs/contributors">
  <img alt="Συνεισφέροντες του Ivy Wallet" src="https://contrib.rocks/image?repo=Ivy-Apps/ivy-wallet" />
</a>

Ιδιαίτερες ευχαριστίες στον Stefan Ilijev, συνιδρυτή και σχεδιαστή του Ivy Wallet, που δημιούργησε το [Ivy design system](https://www.figma.com/file/kSwIa07jcHEHZXo6rzx7dn/Design-System?node-id=0%3A1&mode=dev), καθώς και στους [Aditya](https://github.com/adx69) και [Shymom](https://github.com/SHYMOM) για τη δημιουργική τους συμβολή.

## Άδεια χρήσης

Το Kissos είναι ελεύθερο λογισμικό με άδεια [GNU General Public License v3.0](LICENSE), την ίδια με το Ivy Wallet. Παρέχεται «ως έχει», χωρίς καμία εγγύηση.
