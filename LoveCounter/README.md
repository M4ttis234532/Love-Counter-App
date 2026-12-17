# Love Counter

Android-App (Kotlin + Jetpack Compose) für Paare.

- **Zähler:** Datum und Uhrzeit des Zusammenkommens eintragen, dann live Jahre, Monate, Tage, Stunden, Minuten, Sekunden sowie Gesamtwerte, nächster Monats-/Jahrestag und nächster Meilenstein.
- **Kalender:** Monatsansicht, Einträge wie „Erster Kuss“ mit eigenem Text, Jahrestage werden markiert.
- **Events:** z. B. gemeinsamer Urlaub mit Zeitraum, Beschreibung und Foto-Galerie (Vollbild, Wischen, Löschen).
- **Notizbuch:** Notizen über die andere Person (Allergien, Mag / Mag nicht, Essen & Trinken, Wichtiges, Vergangenheit, Schulzeit, Familie & Freunde, Sonstiges) mit Suche und Kategorie-Filter.
- **Geburtstage:** Geburtstage von Familie und Freunden eintragen (Name, Beziehung, Datum, Geburtsjahr optional). Die Liste ist nach dem nächsten Geburtstag sortiert, mit Countdown und neuem Alter.
- **Fotos ohne App-Limit:** so viele Fotos pro Album, wie das Handy zulässt; über "Aus Dateien" auch unbegrenzt auf einmal.
- **Export:** ein Album oder alle Alben als ZIP (pro Album ein Ordner mit Originalfotos und Info.txt).
- Alles wird lokal auf dem Handy gespeichert (JSON + Fotos im App-Speicher). Hell- und Dunkelmodus.

## Starten

1. Android Studio (aktuelle Version) installieren.
2. `File > Open` und den Ordner `LoveCounter` wählen. Gradle-Sync abwarten (lädt alles automatisch).
3. Handy per USB anschließen (Entwickleroptionen + USB-Debugging an) oder einen Emulator anlegen und auf **Run** klicken.
4. Für eine installierbare Datei: `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
