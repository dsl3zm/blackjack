# Blackjack

A casino-style Blackjack game for Android, built with Kotlin 2.5 and Jetpack Compose (AGP 9.5, Gradle 9.9), targeting Java 25.

## Features

- Green felt table with animated card dealing and flips, chip stacks and a gold-trimmed UI
- Hit, Stand, Double Down and Split (up to 4 hands; split aces get one card each)
- 6-deck shoe, reshuffled at the cut card (~75% penetration)
- Blackjack pays 3:2, dealer stands on all 17s, dealer peeks for blackjack
- Bankroll and lifetime stats saved between sessions; buy back in when you run dry
- Haptic feedback on every tap

## Build & run

Requirements: JDK 25, Android SDK (API 37), a device with USB debugging enabled.

```bash
./gradlew installDebug        # build and install on the connected device
./gradlew testDebugUnitTest   # run the rules tests
```

## Project layout

```
app/src/main/java/com/lysinger/blackjack/
├── game/   Cards, shoe, hand scoring, payout rules, GameViewModel (state machine)
└── ui/     Compose screens: table, playing cards, chips, theme
```
