# Jewelintory

Android-App zur Schmuck-Inventarisierung. Alles bleibt lokal auf dem Gerät.

- Artikelliste mit Foto, Suche und Filter, neuer Artikel über das Plus-Symbol oben rechts
- Felder: Name, Art, Foto, Legierung, Karat, Gewicht (g oder ct), Kettenlänge, Art der Steine, Herkunft, Wert
- Komplette Sicherung und Wiederherstellung als JSON oder mit Passwort als `.jewel` (Fotos eingebettet)

## Sicherungen

Wähle im Sicherungsmenü „Mit Passwort sichern“ und vergib ein langes, eindeutiges Passwort mit mindestens zwölf Zeichen. Bewahre es separat auf. Zum Öffnen einer `.jewel`-Datei dient „Mit Passwort wiederherstellen“. Es gibt keine Möglichkeit, das Passwort zurückzusetzen.

JSON und PDF enthalten Fotos, Herkunft und Werte im Klartext. Wähle dafür einen geschützten Speicherort. Für ältere JSON-Dateien funktioniert weiterhin „Sicherung wiederherstellen“. Prüfe vor dem Ersetzen die angezeigte Anzahl. Ein PDF dient nur zum Lesen und Drucken.

Beim ersten Update auf Datenbankschema 4 werden Eurobeträge auf ganze Cent gerundet. Sichere deinen Bestand vor dem Update.

## Installieren
Unter [Releases](../../releases) die neueste `jewelintory-v….apk` herunterladen und installieren. Alle Releases sind mit demselben Schlüssel signiert und lassen sich als Update über die vorherige Version installieren.

Der Schlüssel liegt öffentlich in `app/signing/`. Wer das Repo kennt, kann also eine eigene, gleich signierte App bauen. Für den privaten Einsatz ist das in Ordnung. Den Schlüssel nicht austauschen, sonst muss die App neu installiert werden und die Daten sind weg (vorher exportieren).

## Versionen
`VERSION` enthält Haupt- und Nebenversion (z. B. `1.0`). Der Patch zählt pro Release hoch. Für einen Sprung auf 1.1 oder 2.0 genügt es, `VERSION` zu ändern.

## Entwicklung
Stack: Kotlin, Jetpack Compose (Material 3), Room, Coil. Das Format der Sicherung ist in `SPEC.md` beschrieben.

```
make setup   # ktlint laden, Gradle-Wrapper prüfen
make check   # lint, format-check, test, build
make format  # Kotlin-Dateien formatieren
```
Voraussetzung: JDK 17 oder neuer und das Android SDK (`ANDROID_HOME`).
