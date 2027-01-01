# Learnit

[![Android CI](https://github.com/arvanyS/learnit-android/actions/workflows/android.yml/badge.svg)](https://github.com/arvanyS/learnit-android/actions/workflows/android.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-8.0%2B-34A853?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-green)

An offline Android app for learning with spaced repetition. **Words** teaches vocabulary with the Leitner box system. **Knowledges** schedules reviews for anything else you study, such as book chapters, lecture notes or formulas.

<p align="center">
  <img src="docs/screenshots/words.jpg" width="200" alt="Word decks"/>
  <img src="docs/screenshots/review.jpg" width="200" alt="Word review"/>
  <img src="docs/screenshots/knowledges.jpg" width="200" alt="Today's learning sets"/>
  <img src="docs/screenshots/details.jpg" width="200" alt="Rich-text notes"/>
</p>

## Features

### Words: Leitner flashcards
- **Decks** for each language or topic, each with its own emoji, color and number of boxes.
- **Bulk import:** paste one `word, meaning` pair per line. The app detects duplicates and invalid lines before saving. Add `, 1` at the end of a line to only ask word → meaning.
- **Leitner boxes:** 8 boxes by default (up to 15). A correct answer moves the word up a box; a wrong answer sends it back to Box 1. Words that pass the last box are marked *Learned*.
- **Typed answers with forgiving checking:** case, accents, punctuation and text in parentheses are ignored. Any one of several meanings is accepted, and small typos count as *almost*.
- **Calendar** showing how many words are due on each day.

| Box | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Review every | 1 day | 2 days | 4 days | 8 days | 16 days | 32 days | 64 days | 128 days |

### Knowledges: spaced-repetition planner
- **Learning sets** with rich-text notes (bold, italic, colors) for examples, page numbers or links.
- **Review schedule:** reviews come after 1, 3, 7, 15, 30, 60, 120 and 240 days. The number of reviews can be raised to 12 per set or per category.
- **✓ / ✗ marking:** ✓ keeps the schedule going, ✗ restarts the set from today. Remember every review and the set is *mastered* 🏆.
- **Categories** with emoji and color, plus one-off reviews for single dates.
- **Calendar, day list and Focus mode.** Reviews left unmarked when the day ends count as remembered, but not toward the streak or recall rate.
- **Stats:** mastered sets, daily streak and recall rate.

### General
- Separate daily reminders for Words and Knowledges at the exact time you choose, listing what is due per deck or category.
- System, light and dark theme.
- Backup and restore of all data to a single JSON file.
- Fully offline: no account, no ads, no tracking.

## Download

Get the latest APK from [**Releases**](../../releases/latest).

Requires **Android 8.0 (API 26)** or newer. You may need to allow "Install unknown apps" for your browser or file manager.

## Tech Stack

| | |
|---|---|
| **Language** | Kotlin |
| **UI** | Jetpack Compose, Material 3, Navigation Compose |
| **Architecture** | MVVM (ViewModel + Kotlin Flow) |
| **Persistence** | Room (Words), kotlinx.serialization JSON (Knowledges, backups), DataStore (settings) |
| **Background** | AlarmManager + BroadcastReceiver for reminders |
| **Build** | Gradle Kotlin DSL, version catalog, KSP |
| **Testing** | JUnit unit tests for the domain logic |

## Project Structure

```
app/src/main/java/com/mctech/learnit/
├── words/          # Vocabulary module
│   ├── data/       #   Room entities, DAOs, repository, backup
│   ├── domain/     #   Leitner rules, answer checker, word parser
│   └── ui/         #   Decks, boxes, review, calendar screens
├── knowledges/     # Spaced-repetition module
│   ├── data/       #   Models, review schedule, rich text
│   └── ui/         #   Calendar, library, editor, categories
├── reminder/       # Daily notifications for both modules
├── ui/             # App shell: home, settings, theme, navigation
└── data/           # Settings repository (DataStore)
```

Domain logic such as the Leitner rules, the answer checker, the word parser and the review schedule is plain Kotlin with no Android dependencies, and is covered by unit tests in `app/src/test`.

## Build from Source

1. Clone the repository:
   ```bash
   git clone https://github.com/arvanyS/learnit-android.git
   ```
2. Open it in Android Studio (JDK 17 or newer).
3. Run the `app` configuration on a device or emulator.

## License

Released under the MIT License. See [LICENSE](LICENSE).
