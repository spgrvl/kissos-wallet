# Kissos Privacy Policy

*Last updated: December 27, 2026*

[Ελληνικά](#πολιτική-απορρήτου-του-kissos)

Kissos is an open-source expense tracker for Android, developed by SG Software. This policy explains what happens to your data when you use the app.

Kissos has no accounts, ads, analytics or tracking of its own, and we run no servers. We never receive your financial data. The code scanner it uses is provided by Google, which collects diagnostic data from it (see below).

## Data on your device

Your accounts, transactions, budgets, categories, merchants and receipt details are stored only on your device. They are left out of Android's cloud backup. If you export a backup or a CSV file, you choose where it goes and are responsible for keeping it safe.

### Bank notifications

This feature is off until you turn it on and give Kissos notification access in Android's settings. Android then shows Kissos every notification, but Kissos reads only those from the apps you pick and ignores the rest. From a payment notification it keeps the amount, currency, payee, time and the app it came from; after you add or dismiss the payment, that record is deleted after 30 days, so the same notification isn't imported twice. For each expense added this way, Kissos also keeps which app it came from, to show it on the expense; this is deleted with the expense and included in backups. If you also turn on keeping unrecognised notifications, the text of those from your picked apps is kept for 7 days, so you can send us the format. None of this leaves your device unless you send it yourself.

### Cards that notify you by email

Some cards, such as Up Hellas, announce payments only by email. If you set one up, you pick the email app that receives those emails. Kissos has no access to your mailbox and never asks for its password; it only sees the notifications that app shows. For each one it first checks the sender's name. If the sender isn't the card you set up, Kissos stops there: it doesn't read the subject or the text, and keeps nothing. If it is, Kissos reads the notification to find the payment, and keeps the same details as for a bank notification. The text of these emails is never kept, even if you turn on keeping unrecognised notifications. You can see what was kept on the card's page and remove the card there at any time.

## Data that leaves your device

Kissos connects to these services only for the reasons below. Each of them can see your IP address and has its own privacy policy.

| Service | When | What is sent |
|---|---|---|
| AADE (Independent Authority for Public Revenue), `aade.gr` | You scan or open a receipt, or the app rechecks a pending one in the background for up to 3 days | The receipt's code |
| Epsilon Digital, EntersoftOne (`e-invoicing.gr`), Impact, Fiscal Sign, Invoice Portal, SimplyCloud, Eskap, ILYDA (`vs.gr`) | You scan or open a receipt issued through that provider, or the app rechecks one in the background | The receipt's link. Epsilon Digital, EntersoftOne and Impact pages load in a hidden browser view, which may use cookies and run the site's own scripts |
| `currency-api.pages.dev` and `cdn.jsdelivr.net` | The app updates exchange rates | Nothing about you; the app downloads a public list of rates |
| GitHub | You open the release notes | Nothing about you; the app downloads the public release list |
| Google Play services | You scan a code, or the app shows a review prompt | Google provides the scanner and the review prompt. The scanner gives Kissos only the text of the code, and Kissos does not have camera permission. Google collects diagnostic data from the scanner, such as the device model, Android and app version, a per-installation identifier and performance figures, under [Google's privacy policy](https://policies.google.com/privacy) |

The details that come back from a receipt lookup, such as the amount, date and shop's tax number, are stored only on your device.

If you report an unsupported receipt, Kissos opens your email app with a draft containing the receipt's code, the app version and the Android version. Nothing is sent unless you send that email.

## Keeping and deleting your data

Your data stays on your device until you delete it. You can erase it with **Settings > Advanced > Delete all user data**, or by uninstalling the app. We hold no copy of it, so we can't restore it for you.

## Changes

We will publish any changes to this policy on this page and update the date above.

## Contact

Questions about this policy: [contact.sgsoftware@gmail.com](mailto:contact.sgsoftware@gmail.com)

Kissos is not affiliated with AADE, the Greek government or any e-invoicing provider.

---

# Πολιτική Απορρήτου του Kissos

*Τελευταία ενημέρωση: 27 Δεκεμβρίου 2026*

Το Kissos είναι μια εφαρμογή ανοιχτού κώδικα για Android για την καταγραφή εξόδων, από την SG Software. Αυτή η πολιτική εξηγεί τι συμβαίνει με τα δεδομένα σας όταν χρησιμοποιείτε την εφαρμογή.

Το Kissos δεν έχει λογαριασμούς χρηστών, διαφημίσεις, δικά του αναλυτικά στοιχεία ή παρακολούθηση, και δεν διατηρούμε διακομιστές. Δεν λαμβάνουμε ποτέ τα οικονομικά σας δεδομένα. Τον σαρωτή κωδικών που χρησιμοποιεί τον παρέχει η Google, η οποία συλλέγει από αυτόν διαγνωστικά στοιχεία (δείτε παρακάτω).

## Δεδομένα στη συσκευή σας

Οι λογαριασμοί, οι συναλλαγές, οι προϋπολογισμοί, οι κατηγορίες, τα καταστήματα και τα στοιχεία των αποδείξεών σας αποθηκεύονται μόνο στη συσκευή σας. Δεν συμπεριλαμβάνονται στο αντίγραφο ασφαλείας του Android στο cloud. Αν εξαγάγετε αντίγραφο ασφαλείας ή αρχείο CSV, εσείς επιλέγετε πού θα αποθηκευτεί και είστε υπεύθυνοι για την ασφάλειά του.

### Ειδοποιήσεις τράπεζας

Η λειτουργία είναι απενεργοποιημένη μέχρι να την ενεργοποιήσετε και να δώσετε στο Kissos πρόσβαση στις ειδοποιήσεις από τις ρυθμίσεις του Android. Τότε το Android δείχνει στο Kissos όλες τις ειδοποιήσεις, αλλά το Kissos διαβάζει μόνο όσες προέρχονται από τις εφαρμογές που επιλέγετε και αγνοεί τις υπόλοιπες. Από μια ειδοποίηση πληρωμής κρατά το ποσό, το νόμισμα, τον δικαιούχο, την ώρα και την εφαρμογή από την οποία ήρθε· αφού προσθέσετε ή απορρίψετε την πληρωμή, η εγγραφή διαγράφεται μετά από 30 ημέρες, ώστε η ίδια ειδοποίηση να μην καταχωρηθεί δύο φορές. Για κάθε έξοδο που προστίθεται έτσι, το Kissos κρατά επίσης από ποια εφαρμογή ήρθε, για να το δείχνει στο έξοδο· αυτό διαγράφεται μαζί με το έξοδο και περιλαμβάνεται στα αντίγραφα ασφαλείας. Αν ενεργοποιήσετε και τη διατήρηση ειδοποιήσεων που δεν αναγνωρίστηκαν, το κείμενο όσων προέρχονται από τις εφαρμογές που επιλέξατε κρατιέται για 7 ημέρες, ώστε να μπορείτε να μας στείλετε τη μορφή τους. Τίποτα από αυτά δεν φεύγει από τη συσκευή σας, εκτός αν το στείλετε εσείς.

### Κάρτες που σας ειδοποιούν με email

Κάποιες κάρτες, όπως η Up Hellas, ενημερώνουν για τις πληρωμές μόνο με email. Αν ρυθμίσετε μία, επιλέγετε την εφαρμογή email στην οποία έρχονται αυτά τα email. Το Kissos δεν έχει πρόσβαση στο γραμματοκιβώτιό σας και δεν ζητά ποτέ τον κωδικό του· βλέπει μόνο τις ειδοποιήσεις που εμφανίζει αυτή η εφαρμογή. Σε καθεμία ελέγχει πρώτα το όνομα του αποστολέα. Αν δεν είναι η κάρτα που ρυθμίσατε, το Kissos σταματά εκεί: δεν διαβάζει το θέμα ούτε το κείμενο και δεν κρατά τίποτα. Αν είναι, διαβάζει την ειδοποίηση για να βρει την πληρωμή και κρατά τα ίδια στοιχεία όπως από μια ειδοποίηση τράπεζας. Το κείμενο αυτών των email δεν κρατιέται ποτέ, ακόμα και αν ενεργοποιήσετε τη διατήρηση ειδοποιήσεων που δεν αναγνωρίστηκαν. Μπορείτε να δείτε τι κρατήθηκε στη σελίδα της κάρτας και να την αφαιρέσετε από εκεί οποιαδήποτε στιγμή.

## Δεδομένα που φεύγουν από τη συσκευή σας

Το Kissos συνδέεται με τις παρακάτω υπηρεσίες μόνο για τους λόγους που αναφέρονται. Καθεμία μπορεί να δει τη διεύθυνση IP σας και έχει τη δική της πολιτική απορρήτου.

| Υπηρεσία | Πότε | Τι αποστέλλεται |
|---|---|---|
| ΑΑΔΕ (Ανεξάρτητη Αρχή Δημοσίων Εσόδων), `aade.gr` | Όταν σαρώνετε ή ανοίγετε μια απόδειξη, ή όταν η εφαρμογή ελέγχει ξανά στο παρασκήνιο μια εκκρεμή απόδειξη, για έως 3 ημέρες | Ο κωδικός της απόδειξης |
| Epsilon Digital, EntersoftOne (`e-invoicing.gr`), Impact, Fiscal Sign, Invoice Portal, SimplyCloud, Eskap, ILYDA (`vs.gr`) | Όταν σαρώνετε ή ανοίγετε μια απόδειξη αυτού του παρόχου, ή όταν η εφαρμογή την ελέγχει ξανά στο παρασκήνιο | Ο σύνδεσμος της απόδειξης. Οι σελίδες των Epsilon Digital, EntersoftOne και Impact φορτώνονται σε κρυφή προβολή προγράμματος περιήγησης, η οποία μπορεί να χρησιμοποιεί cookies και να εκτελεί τον κώδικα της ίδιας της σελίδας |
| `currency-api.pages.dev` και `cdn.jsdelivr.net` | Όταν η εφαρμογή ενημερώνει τις ισοτιμίες | Τίποτα που να σας αφορά· η εφαρμογή κατεβάζει μια δημόσια λίστα ισοτιμιών |
| GitHub | Όταν ανοίγετε τις σημειώσεις έκδοσης | Τίποτα που να σας αφορά· η εφαρμογή κατεβάζει τη δημόσια λίστα εκδόσεων |
| Υπηρεσίες Google Play | Όταν σαρώνετε έναν κωδικό, ή όταν η εφαρμογή εμφανίζει αίτημα αξιολόγησης | Η Google παρέχει τον σαρωτή και το αίτημα αξιολόγησης. Ο σαρωτής δίνει στο Kissos μόνο το κείμενο του κωδικού, και το Kissos δεν έχει άδεια χρήσης της κάμερας. Η Google συλλέγει από τον σαρωτή διαγνωστικά στοιχεία, όπως το μοντέλο της συσκευής, την έκδοση του Android και της εφαρμογής, ένα αναγνωριστικό εγκατάστασης και στοιχεία απόδοσης, σύμφωνα με την [πολιτική απορρήτου της Google](https://policies.google.com/privacy?hl=el) |

Τα στοιχεία που επιστρέφονται από την αναζήτηση μιας απόδειξης, όπως το ποσό, η ημερομηνία και το ΑΦΜ του καταστήματος, αποθηκεύονται μόνο στη συσκευή σας.

Αν αναφέρετε μια απόδειξη που δεν υποστηρίζεται, το Kissos ανοίγει την εφαρμογή email σας με ένα πρόχειρο που περιέχει τον κωδικό της απόδειξης, την έκδοση της εφαρμογής και την έκδοση του Android. Δεν αποστέλλεται τίποτα αν δεν στείλετε εσείς το email.

## Διατήρηση και διαγραφή δεδομένων

Τα δεδομένα σας παραμένουν στη συσκευή σας μέχρι να τα διαγράψετε. Μπορείτε να τα διαγράψετε από τις **Ρυθμίσεις > Για προχωρημένους > Διαγραφή όλων των δεδομένων** ή απεγκαθιστώντας την εφαρμογή. Δεν κρατάμε αντίγραφό τους, οπότε δεν μπορούμε να τα επαναφέρουμε για εσάς.

## Αλλαγές

Τυχόν αλλαγές σε αυτή την πολιτική θα δημοσιεύονται σε αυτή τη σελίδα, με ενημέρωση της παραπάνω ημερομηνίας.

## Επικοινωνία

Ερωτήσεις για αυτή την πολιτική: [contact.sgsoftware@gmail.com](mailto:contact.sgsoftware@gmail.com)

Το Kissos δεν συνδέεται με την ΑΑΔΕ, το ελληνικό Δημόσιο ή κάποιον πάροχο ηλεκτρονικής τιμολόγησης.
