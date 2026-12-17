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
- Felder: Name (Pflicht, steht im Formular ganz oben), Art (Pflicht), Foto, Legierung, Karat (1 bis 24), Gewicht (wahlweise in g oder ct, 1 ct = 0,2 g; die Einheit wird pro Artikel gespeichert), Maße, Art der Steine, Herkunft (Freitext: Ort, Person, Geschäft, Marke …), Wert (€).
- Art: Drop-down mit über 100 Schmuckarten (Ringe, Armreifen, Ketten, Armbänder, Ohrschmuck, Anhänger, Broschen, Uhren, Piercings, Haarschmuck, lose Steine, Münzen …) und "Andere" am Ende. Eintippen filtert: zuerst Einträge, die so beginnen ("Oh" → Ohrclip, Ohrring, Ohrschmuck …), dann Wortanfänge, dann Treffer mitten im Wort. "Andere" blendet das Pflichtfeld "Eigene Art" ein; dessen Text wird als Art gespeichert und steht auf der Karte und im Filter. Eingetippter Text, der keine Art der Liste ist (Groß-/Kleinschreibung egal), wird nicht gespeichert, sondern markiert.
- Legierung: Drop-down mit Kürzel und Name (z. B. GG · Gelbgold, RG · Rotgold, WG · Weißgold, Pt · Platin, St · Stahl / Edelstahl, AG · Silber, dazu weitere Gold-, Silber-, Platin- und Unedelmetalle sowie Materialien wie Leder oder Holz) und "Andere" mit Freitextfeld. Suche wie bei der Art, über Kürzel und Name. Gespeichert wird das Kürzel (bei "Andere" der Text); angezeigt und durchsucht werden Kürzel und Name. Optional.
- Karat: Bei gültigem Wert steht der Feingehalt darunter (z. B. 14 → 585, 18 → 750).
- Maße hängen von der Art ab: Ringe Ringgröße (EU), Durchmesser, Höhe, Dicke; Armreifen Durchmesser, Höhe, Dicke; Ketten und Armbänder Länge (cm), Breite, Dicke; Creolen und Nasenringe Durchmesser, Dicke; Anhänger, Ohrschmuck, Broschen und Ähnliches Höhe, Breite, Dicke; Uhren Durchmesser, Höhe, Länge. Ohne Art, bei "Andere" und beim Schmuckset alle Maße. Maße in mm, Länge in cm. Ein schon ausgefülltes Maß bleibt sichtbar, wenn die Art wechselt.
- Bestehende Artikel: Eine Art oder Legierung aus der Liste (auch in Mehrzahl, z. B. "Ohrringe") wird beim Bearbeiten als Eintrag der Liste gewählt, sonst als "Andere" mit dem bisherigen Text. Am gespeicherten Text ändert sich bis zum nächsten Speichern nichts.
- Alle Eingabefelder im Formular sind einzeilig und gleich hoch; lange Labels werden gekürzt.
- Gewicht wird ungerundet gespeichert und im Formular angezeigt (0,005 g bleibt 0,005).
- Foto per Kamera oder Galerie. Die Kamera ist eine eigene Ansicht (CameraX), die immer mit der Rückkamera startet und beim ersten Mal die Kamera-Berechtigung erfragt; wird sie verweigert oder fehlt die Kamera, erscheint ein Hinweis mit "Zurück" (Galerie bleibt möglich). Das Foto wird auf höchstens 1280 px lange Kante verkleinert und als JPEG im App-Speicher abgelegt. Foto lässt sich ersetzen oder entfernen.
- Fehlerfall: Lässt sich ein Foto nicht lesen, erscheint ein Hinweis mit Ursache (z. B. Bildformat, Speicher, Zugriff) unter dem Foto und im Log; das bisherige Foto bleibt. Ein defekter EXIF-Block verhindert das Foto nicht.
- Eingaben und ein gerade aufgenommenes Foto bleiben erhalten, wenn Android die App beim Drehen oder im Hintergrund neu aufbaut.
- Zahlen akzeptieren Komma und Punkt. Zahlenfelder zeigen schon beim Tippen Tausenderpunkte (1.234.567,5) und die Einheit im Feld (g bzw. ct, €, cm, mm; Ringgröße ohne Einheit). Die Punkte sind nur Anzeige, der Cursor springt passend darüber. Ein getippter Punkt wird zum Dezimalkomma; eingefügter Text mit Komma oder mehreren Punkten gilt als deutsch formatiert ("1.234,5"). Andere Zeichen werden nicht angenommen, Karat nimmt nur Ziffern. Mehrdeutige Eingaben werden verworfen. Einheitenwechsel rechnen das vorhandene Gewicht um. Geldbeträge werden in ganzen Cent gespeichert, ältere Beträge auf Cent gerundet.
- Fehlerfall: Fehlender Name, fehlende oder unbekannte Art, "Andere" ohne eigenen Text, unbekannte Legierung, ungültige Zahl oder Karat außerhalb 1 bis 24 markiert das Feld mit Hinweis, es wird nicht gespeichert.
- Zurückgehen ohne Speichern verwirft Änderungen und ein neu aufgenommenes Foto.
- Mehrfaches Tippen auf Speichern oder Zurück wirkt nur einmal.
- Löschen fragt nach und entfernt Artikel und Foto.

### Suche und Filter
- Suchfeld durchsucht alle Felder (auch Name, Art, Kürzel und Name der Legierung, Maße) gleichzeitig, Gewichte in Karat auch mit ihrem Gramm-Wert, ohne Groß-/Kleinschreibung; mehrere Wörter müssen alle vorkommen. Zahlen werden mit Komma und mit Punkt gefunden.
- Filter: zwei Drop-downs über der Liste, "Art" und "Herkunft". Zur Auswahl stehen "Alle" und die in der App vorhandenen Werte des Feldes (ohne leere, Dubletten ohne Rücksicht auf Groß-/Kleinschreibung zusammengefasst, alphabetisch). Ein gewählter Wert passt genau (ohne Groß-/Kleinschreibung und Leerzeichen am Rand), nicht als Teilwort. Der gewählte Wert steht im Drop-down ("Art: Ring"). "Alle" hebt den Filter auf. Suche und Filter wirken zusammen.

### Export und Wiederherstellung
- Speichern-Symbol oben rechts öffnet das Menü "Sicherung exportieren (.json)" (Systemdialog, Dateiname `jewelintory-<Datum>.json`), "Liste als PDF exportieren (.pdf)" und "Sicherung wiederherstellen".
- PDF: druckbare Liste aller Artikel (unabhängig von Suche und Filter, neueste zuerst), A4 hoch, Dateiname `jewelintory-<Datum>.pdf`. Kopf auf Seite 1: "Schmuckinventar", Datum, Anzahl, Gesamtwert; Folgeseiten mit kurzem Kopf; unten "Seite x von n". Je Artikel ein Block mit Foto links (verkleinert, Seitenverhältnis bleibt; ohne Foto ein Platzhalter) und rechts Name als Überschrift und die ausgefüllten Angaben (Art, Legierung mit Kürzel, Karat mit Feingehalt, Gewicht, Maße, Steine, Herkunft, Wert), lange Texte umgebrochen. Überlange Blöcke werden auf Folgeseiten fortgesetzt. Erzeugt mit dem PdfDocument des Android-SDK, ohne weitere Bibliothek. Meldung danach: "<n> Artikel als PDF exportiert (<x> Seiten)". Fehlerfall: Fehlermeldung, die angefangene Datei wird gelöscht. Ein unlesbares Foto erscheint als Platzhalter und steht im Log.
- Eine Datei enthält alle Artikel samt Fotos (Base64 eingebettet): ein einzelnes, überall kopierbares Backup. Format: `{"format":"jewelintory","version":1,"exportedAt":…,"items":[…]}`, wird als Datenstrom geschrieben und gelesen. Name, Art, Gewichtseinheit (`weightUnit`, "g" oder "ct"; `weightGrams` bleibt in Gramm) und die Maße (`widthMm`, `heightMm`, `thicknessMm`, `diameterMm`, `ringSize`; Länge weiter als `chainLengthCm`) sind optionale Felder: Sicherungen ohne sie lassen sich weiter importieren (leer bzw. "g"), die Version bleibt 1. Ein negatives Maß ist ein Fehler. Eine andere Einheit ist ein Fehler.
- Erinnerung: Beim App-Start erscheint der Dialog "Sicherung empfohlen" mit "Jetzt exportieren" und "Später", wenn es Artikel gibt und die letzte erfolgreiche Sicherung oder das letzte "Später" mindestens 7 Tage zurückliegt. Gespeichert wird nur dieser Zeitpunkt (lokal). Beim ersten Start beginnt die Frist, eine neue Installation erinnert also nicht sofort. "Jetzt exportieren" öffnet den Export; erst ein erfolgreicher Export setzt die Frist neu. "Später" oder Wegtippen setzt sie ebenfalls neu. Liegt der Zeitpunkt in der Zukunft (Uhr zurückgestellt), wird erinnert.
- Bestehende Datenbanken werden beim App-Update ohne Datenverlust migriert.
- JSON und PDF erhalten vor dem Export einen Datenschutzhinweis. Das Menü bietet zusätzlich passwortgeschützten Export und Import als `.jewel`. Dateiaufbau für Version 1 in Reihenfolge: ASCII JEWEL1, 16 zufällige Salt-Bytes und ein Tink-Stream mit dem JSON-Inhalt. PBKDF2-HMAC-SHA256 mit 600000 Iterationen und 256 Bit, AES-GCM-HKDF mit HmacSha256, 32 Byte Schlüssel, Segmentgröße 65536, Offset 0, JEWEL1 als assoziierte Daten.
- Wiederherstellen prüft Format, Version 1, Artikelliste, eindeutige positive IDs und Fotos vor der Rückfrage. Höchstens 100000 Artikel, 65536 Zeichen pro Textfeld und 4 MiB pro Foto bei maximal 1280 Pixeln Kantenlänge. Die Bestätigung zeigt die Anzahl an und warnt bei leerer Liste. Abbrechen behält die aktuellen Daten.
- Fehlerfall: Keine gültige Sicherung, defekte Werte, doppelte Artikel-IDs oder neuere Version: Fehlermeldung, bisheriger Bestand bleibt unverändert, keine Foto-Reste.
- Fehlerfall Export: Fehlermeldung, die angefangene Datei wird gelöscht.

### Release
- Jeder Push auf main erzeugt nach grüner CI (Lint, Tests, Build) ein GitHub Release `vMAJOR.MINOR.PATCH` mit signierter APK. `versionCode` ist die Run-Nummer des Release-Workflows.

## Bewusst nicht enthalten
- Cloud-Sync, Konten, mehrere Nutzer
- Mehrere Fotos pro Artikel
- Währungen außer Euro, Tags

## Offene Fragen
- Keine.
