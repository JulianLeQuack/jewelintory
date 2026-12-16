# Jewelintory

Android-App zur Inventarisierung von Schmuck für den privaten Gebrauch: Artikel mit Foto und Eckdaten erfassen, durchsuchen, filtern, als JSON sichern und wiederherstellen. Alle Daten bleiben lokal auf dem Gerät. UI-Sprache ist Deutsch. Details in SPEC.md.

## Stack
Kotlin, Jetpack Compose mit Material 3, Room (lokale Datenbank, KSP), Coil (Bilder), Navigation Compose. Gradle mit Version Catalog (`gradle/libs.versions.toml`). minSdk 26, Zielplattform Android.
Tests: JUnit 4 und Robolectric auf der JVM (`app/src/test`); zusätzlich Compose-UI-Tests auf einem Emulator (`app/src/androidTest`, nur PR-CI), weil Robolectric Bitmap, Fotoimport und Systemdialoge nur vortäuscht. Formatierung: ktlint (festgepinntes JAR, `.editorconfig`), `make format` formatiert. Lint: Android Lint, Warnungen sind Fehler. Kotlin-Compilerwarnungen sind Fehler.
Release: Jeder Push auf `main` baut nach grüner CI per `.github/workflows/release.yml` eine signierte APK und legt ein GitHub Release an. Version = `VERSION` (major.minor) plus Patch. Der Signaturschlüssel liegt bewusst im Repo (`app/signing/`) und darf nicht ausgetauscht werden, sonst lassen sich Updates nicht über die alte Version installieren.
Lokal ohne Android-SDK (z. B. Cloud-Threads) lässt sich nur `make format-check` ausführen; Lint, Tests und Build laufen in der CI.

## Befehle
Nur über `make`: `setup`, `lint`, `format-check`, `test`, `build`, `test-ui` (Emulator-Tests in `app/src/androidTest`, laufen nur in der CI-Pipeline `emulator.yml`, nicht in `make check`). Vor jedem PR `make check` (alles, Ausgabe nur bei Fehlern).

## Ablauf
SPEC.md → Code mit Tests → `make check` → PR. Nie in den Default-Branch pushen, nie mergen.
- Verhalten steht als Stichpunkte in `SPEC.md`. Ändert sich Verhalten, im selben PR `SPEC.md` anpassen. Reine Refactorings, Abhängigkeiten und Tooling brauchen keine Spec-Änderung.
- Neue Logik bekommt Tests, Fehlerfälle eingeschlossen, wo es Eingaben gibt. Reine Oberfläche und Texte brauchen keine Tests.
- Bug: zuerst ein Regressionstest, der aus dem richtigen Grund fehlschlägt, dann der kleinste Fix. Der Testname beschreibt den Bug (oder nennt die Issue-Nummer).
- Unklar: fragen, nicht raten. Bei kleinen Entscheidungen die einfachste Variante wählen und im PR nennen.

## Regeln
- Einfachste Lösung, nichts Spekulatives. Neue Abhängigkeit im PR in einem Satz begründen.
- Eingaben validieren, keine Secrets im Repo, keine verschluckten Fehler.
- Tests, Checks und CI nie abschwächen, um etwas grün zu bekommen. Wenn eine Prüfung im Weg steht: Nutzer fragen.
- CI-Fehler: ein Versuch, dann Nutzer fragen.

## Kontext sparen
- Erst grep, dann nur die relevanten Zeilen lesen. Dateien nicht erneut lesen.
- Befehle mit langer Ausgabe in eine Logdatei umleiten und nur Fehler lesen. `git diff --stat` vor `git diff`.
