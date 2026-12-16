# Jewelintory

## Worum es geht
Android-App für eine Person, die ihren Schmuck inventarisiert. Artikel werden mit Foto und Eckdaten erfasst, sind durchsuchbar und filterbar und lassen sich als eine JSON-Datei sichern und wiederherstellen. Alles bleibt lokal auf dem Gerät, ohne Konto und ohne Server. UI auf Deutsch, Farbschema dunkelgrün (primär) und gold (sekundär).

## Erste Version
1. Artikelliste mit Plus-Symbol oben rechts
2. Artikel anlegen, bearbeiten, löschen
3. Suche und Filter auf der Liste
4. Export und Wiederherstellung als .json
5. Signierte APK pro Push auf main als GitHub Release

## Verhalten

### Artikelliste
- Startseite zeigt alle Artikel, neueste zuerst, scrollbar (Foto-Vorschau, Legierung, Karat, Gewicht, Kettenlänge, Steine, Herkunft, Wert).
- Plus-Symbol oben rechts öffnet ein leeres Formular, Tippen auf einen Artikel öffnet ihn zum Bearbeiten.
- Zeile über der Liste: Anzahl der angezeigten Artikel und Summe der Werte.
- Leere Liste: Hinweis auf das Plus-Symbol. Keine Treffer: Hinweis, Suche oder Filter anzupassen.

### Artikel
- Felder: Foto, Legierung, Karat (1 bis 24), Gewicht (g), Kettenlänge (cm), Art der Steine, Herkunft (Freitext: Ort, Person, Geschäft, Marke …), Wert (€).
- Foto per Kamera oder Galerie, wird auf höchstens 1280 px lange Kante verkleinert und als JPEG im App-Speicher abgelegt. Foto lässt sich ersetzen oder entfernen.
- Fehlerfall: Lässt sich ein Foto nicht lesen, erscheint ein Hinweis mit Ursache (z. B. Bildformat, Speicher, Zugriff) unter dem Foto und im Log; das bisherige Foto bleibt. Ein defekter EXIF-Block verhindert das Foto nicht.
- Eingaben und ein gerade aufgenommenes Foto bleiben erhalten, wenn Android die App beim Drehen oder im Hintergrund neu aufbaut.
- Zahlen akzeptieren Komma und Punkt.
- Fehlerfall: Ungültige Zahl oder Karat außerhalb 1 bis 24 markiert das Feld, es wird nicht gespeichert. Ein komplett leerer Artikel (ohne Foto) wird nicht gespeichert.
- Zurückgehen ohne Speichern verwirft Änderungen und ein neu aufgenommenes Foto.
- Mehrfaches Tippen auf Speichern oder Zurück wirkt nur einmal.
- Löschen fragt nach und entfernt Artikel und Foto.

### Suche und Filter
- Suchfeld durchsucht alle Felder gleichzeitig, ohne Groß-/Kleinschreibung; mehrere Wörter müssen alle vorkommen. Zahlen werden mit Komma und mit Punkt gefunden.
- Filter (Sheet): Legierung, Steine, Herkunft (enthält), Karat, Gewicht, Kettenlänge und Wert (von/bis), nur mit Foto. Suche und Filter wirken zusammen. Die Zahl der aktiven Filter steht am Filter-Button.
- Fehlerfall: Ungültige Zahl, Karat außerhalb 1 bis 24 oder "von" größer als "bis" markiert den Bereich, der Filter wird nicht übernommen.
- Bereichsfilter schließen Artikel ohne den jeweiligen Wert aus.

### Export und Wiederherstellung
- Menü oben rechts: "Sicherung exportieren (.json)" über den Systemdialog, Dateiname `jewelintory-<Datum>.json`.
- Eine Datei enthält alle Artikel samt Fotos (Base64 eingebettet): ein einzelnes, überall kopierbares Backup. Format: `{"format":"jewelintory","version":1,"exportedAt":…,"items":[…]}`, wird als Datenstrom geschrieben und gelesen.
- Wiederherstellen ersetzt den kompletten Bestand nach Rückfrage.
- Fehlerfall: Keine gültige Sicherung, defekte Werte, doppelte Artikel-IDs oder neuere Version: Fehlermeldung, bisheriger Bestand bleibt unverändert, keine Foto-Reste.
- Fehlerfall Export: Fehlermeldung, die angefangene Datei wird gelöscht.

### Release
- Jeder Push auf main erzeugt nach grüner CI (Lint, Tests, Build) ein GitHub Release `vMAJOR.MINOR.PATCH` mit signierter APK. `versionCode` ist die Run-Nummer des Release-Workflows.

## Bewusst nicht enthalten
- Cloud-Sync, Konten, mehrere Nutzer
- Mehrere Fotos pro Artikel
- Währungen außer Euro, Kategorien oder Tags

## Offene Fragen
- Keine.
