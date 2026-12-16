# Jewelintory

## Worum es geht
Android-App für eine Person, die ihren Schmuck inventarisiert. Artikel werden mit Foto und Eckdaten erfasst, sind durchsuchbar und filterbar und lassen sich als eine JSON-Datei sichern und wiederherstellen. Alles bleibt lokal auf dem Gerät, ohne Konto und ohne Server. UI auf Deutsch, Farbschema dunkelgrün (primär, #0B3326) und helles Gold (sekundär, #EBC85F); Gold auf Grün und Text auf Gold erfüllen WCAG AAA (mindestens 7:1). Karten heben sich deutlich vom Hintergrund ab (hell: weiße Karten mit Rahmen auf #ECE9E0, dunkel: #2A4237 auf #0A1712).

## Erste Version
1. Artikelliste mit Plus-Symbol oben rechts
2. Artikel anlegen, bearbeiten, löschen
3. Suche und Filter auf der Liste
4. Export und Wiederherstellung als .json
5. Signierte APK pro Push auf main als GitHub Release

## Verhalten

### Artikelliste
- Startseite zeigt alle Artikel, neueste zuerst, scrollbar. Eine Karte zeigt nur Foto-Vorschau, Name als Überschrift, darunter Art und Herkunft, rechts den Wert. Leere Felder fehlen. Ohne Name ist die Art die Überschrift (und steht nicht doppelt), ohne beides steht "Artikel ohne Name".
- Plus-Symbol oben rechts (goldene Fläche, gleich groß wie das Sicherungs-Symbol) öffnet ein leeres Formular, Tippen auf einen Artikel öffnet ihn zum Bearbeiten.
- Zeile über der Liste: Anzahl der angezeigten Artikel und Summe der Werte.
- Leere Liste: Hinweis auf das Plus-Symbol. Keine Treffer: Hinweis, Suche oder Filter anzupassen.

### Artikel
- Felder: Name (steht im Formular ganz oben), Art (Freitext, z. B. Kette, Ring), Foto, Legierung, Karat (1 bis 24), Gewicht (wahlweise in g oder ct, 1 ct = 0,2 g; die Einheit wird pro Artikel gespeichert), Kettenlänge (cm), Art der Steine, Herkunft (Freitext: Ort, Person, Geschäft, Marke …), Wert (€).
- Alle Eingabefelder im Formular sind einzeilig und gleich hoch; lange Labels werden gekürzt.
- Gewicht wird ungerundet gespeichert und im Formular angezeigt (0,005 g bleibt 0,005).
- Foto per Kamera oder Galerie, wird auf höchstens 1280 px lange Kante verkleinert und als JPEG im App-Speicher abgelegt. Foto lässt sich ersetzen oder entfernen.
- Fehlerfall: Lässt sich ein Foto nicht lesen, erscheint ein Hinweis mit Ursache (z. B. Bildformat, Speicher, Zugriff) unter dem Foto und im Log; das bisherige Foto bleibt. Ein defekter EXIF-Block verhindert das Foto nicht.
- Eingaben und ein gerade aufgenommenes Foto bleiben erhalten, wenn Android die App beim Drehen oder im Hintergrund neu aufbaut.
- Zahlen akzeptieren Komma und Punkt.
- Fehlerfall: Ungültige Zahl oder Karat außerhalb 1 bis 24 markiert das Feld, es wird nicht gespeichert. Ein komplett leerer Artikel (ohne Foto) wird nicht gespeichert.
- Zurückgehen ohne Speichern verwirft Änderungen und ein neu aufgenommenes Foto.
- Mehrfaches Tippen auf Speichern oder Zurück wirkt nur einmal.
- Löschen fragt nach und entfernt Artikel und Foto.

### Suche und Filter
- Suchfeld durchsucht alle Felder (auch Name und Art) gleichzeitig, Gewichte in Karat auch mit ihrem Gramm-Wert, ohne Groß-/Kleinschreibung; mehrere Wörter müssen alle vorkommen. Zahlen werden mit Komma und mit Punkt gefunden.
- Filter: zwei Drop-downs über der Liste, "Art" und "Herkunft". Zur Auswahl stehen "Alle" und die in der App vorhandenen Werte des Feldes (ohne leere, Dubletten ohne Rücksicht auf Groß-/Kleinschreibung zusammengefasst, alphabetisch). Ein gewählter Wert passt genau (ohne Groß-/Kleinschreibung und Leerzeichen am Rand), nicht als Teilwort. Der gewählte Wert steht im Drop-down ("Art: Ring"). "Alle" hebt den Filter auf. Suche und Filter wirken zusammen.

### Export und Wiederherstellung
- Speichern-Symbol oben rechts öffnet das Menü "Sicherung exportieren (.json)" (Systemdialog, Dateiname `jewelintory-<Datum>.json`) und "Sicherung wiederherstellen".
- Eine Datei enthält alle Artikel samt Fotos (Base64 eingebettet): ein einzelnes, überall kopierbares Backup. Format: `{"format":"jewelintory","version":1,"exportedAt":…,"items":[…]}`, wird als Datenstrom geschrieben und gelesen. Name, Art und Gewichtseinheit (`weightUnit`, "g" oder "ct"; `weightGrams` bleibt in Gramm) sind optionale Felder: Sicherungen ohne sie lassen sich weiter importieren (leer bzw. "g"), die Version bleibt 1. Eine andere Einheit ist ein Fehler.
- Erinnerung: Beim App-Start erscheint der Dialog "Sicherung empfohlen" mit "Jetzt exportieren" und "Später", wenn es Artikel gibt und die letzte erfolgreiche Sicherung oder das letzte "Später" mindestens 7 Tage zurückliegt. Gespeichert wird nur dieser Zeitpunkt (lokal). Beim ersten Start beginnt die Frist, eine neue Installation erinnert also nicht sofort. "Jetzt exportieren" öffnet den Export; erst ein erfolgreicher Export setzt die Frist neu. "Später" oder Wegtippen setzt sie ebenfalls neu. Liegt der Zeitpunkt in der Zukunft (Uhr zurückgestellt), wird erinnert.
- Bestehende Datenbanken werden beim App-Update ohne Datenverlust migriert.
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
