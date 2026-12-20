# Poptomic

Ein Strategiespiel für 2 Personen auf Android. Die Spieler legen abwechselnd Körner auf ein Gitter aus Quadraten.
Ist ein Feld voll, poppt es auf wie Popcorn, verteilt seine Körner an die Nachbarn und erobert sie.
So entstehen Kettenreaktionen. Wer keine Felder mehr hat, ist raus.

## Regeln

| Feldtyp | Nachbarn | Platzt bei |
| --- | --- | --- |
| Ecke | 2 | 2 Körnern |
| Rand | 3 | 3 Körnern |
| Innen | 4 | 4 Körnern |

1. Der Spieler am Zug legt ein Korn in ein leeres oder eigenes Feld.
2. Erreicht ein Feld seine Kapazität, wird es leer und gibt je ein Korn an jeden Nachbarn ab.
3. Jeder Nachbar, der ein Korn erhält, gehört danach dem platzenden Spieler, mit allen Körnern darin.
4. Felder, die dadurch voll werden, platzen in der nächsten Welle. Alle gleichzeitig vollen Felder platzen zusammen.
5. Hat ein Spieler keine Felder mehr, nachdem beide mindestens einmal gezogen haben, gewinnt der andere.
   Die Kette endet in diesem Moment.

## Stand: Phase 1

- Spiellogik in reinem Kotlin (`app/src/main/java/com/poptomic/engine`), ohne Android-Abhängigkeiten
- 14 Unit-Tests, darunter 300 Zufallspartien, die prüfen, dass jedes Spiel endet und kein Korn verloren geht
- Startbildschirm: Feldgröße 3–12 × 3–16 (Schnellwahl Klein, Mittel, Groß), Spielernamen
- Spielfeld mit Mulden, die die Kapazität jedes Feldes zeigen
- Kettenreaktionen laufen Welle für Welle ab, platzende Felder leuchten kurz auf
- 2 Spieler an einem Gerät, Rückgängig, Revanche

Seit Phase 2 (Teil 1):

- Popcorn-Ton (`app/src/main/res/raw/pop.ogg`) bei jedem platzenden Feld, mit wechselnder Tonhöhe,
  Lautstärke und Stereo-Position; in langen Ketten prasselt es
- Menü im Kino-Popcorn-Stil: Vorhang, Logo-Plakette, gestreifte Tüten, goldene Lichtspuren
- Jeder Tipp im Menü – auch auf Knöpfe oder daneben – lässt ein Korn aufpoppen, das unten auf einen Haufen fällt
- Ton im Menü an- und abschaltbar
- Spielfeld halbtransparent im Kino-Stil; für jedes platzende Feld poppt ein Popcorn mit Rand
  in der Spielerfarbe auf und fällt auf den Haufen hinter dem Spielfeld
- Spielende: Popcorn-Tüten mit der Anzahl geplatzter Felder je Spieler
- Navigationstasten sind ausgeblendet und erscheinen nach Hochwischen vom unteren Rand
- Vorschaubilder des Menüs: `./gradlew recordPaparazziDebug` → `app/src/test/snapshots/images/`

## Bauen

Voraussetzungen: Android Studio (Ladybug oder neuer) oder JDK 17 mit Android SDK 35.

```bash
./gradlew testDebugUnitTest   # Tests der Spiellogik und Vorschaubilder
./gradlew assembleDebug       # APK unter app/build/outputs/apk/debug/
```

Bei jedem Push baut GitHub Actions die Debug-APK und führt die Tests aus.
Die APK liegt danach unter **Actions → letzter Lauf → Artifacts → poptomic-debug-apk**.

## Aufbau

```
app/src/main/java/com/poptomic/
├── engine/        Spiellogik: Board, GameState, Engine.play()
├── ui/            Compose-Oberfläche: SetupScreen, GameScreen, BoardView, GameViewModel
└── MainActivity.kt
```
