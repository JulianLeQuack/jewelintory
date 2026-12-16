# Befehlsvertrag des Projekts: Claude, CI und Menschen rufen nur diese Targets auf.
# Stack: Kotlin, Jetpack Compose, Gradle. Format-Prüfung mit ktlint (festgepinntes JAR von Maven Central).
.RECIPEPREFIX = >
.PHONY: setup lint format-check test build schema-check check format

CHECKS = lint format-check test build schema-check

GRADLE = ./gradlew --console=plain --no-daemon
KTLINT_VERSION = 1.5.0
KTLINT_SHA256 = a27854622198800f50971a049dcdba38f2105d47e7e7258786c7d28045c5735d
KTLINT_JAR = build/tools/ktlint-$(KTLINT_VERSION).jar
KTLINT_URL = https://repo.maven.apache.org/maven2/com/pinterest/ktlint/ktlint-cli/$(KTLINT_VERSION)/ktlint-cli-$(KTLINT_VERSION)-all.jar
KOTLIN_FILES = "app/src/**/*.kt" "*.kts" "app/*.kts"

setup:          ## Werkzeuge laden (ktlint, geprüft per SHA-256) und Gradle-Wrapper vorbereiten
> @mkdir -p build/tools
> @test -f $(KTLINT_JAR) || curl -fsSL -o $(KTLINT_JAR) $(KTLINT_URL)
> @echo "$(KTLINT_SHA256)  $(KTLINT_JAR)" | sha256sum -c - >/dev/null
> @$(GRADLE) --version >/dev/null

lint:           ## Android Lint (Warnungen sind Fehler); Kotlin-Warnungen sind Compilerfehler
> @$(GRADLE) :app:lintDebug

format-check:   ## Formatierung prüfen, ohne zu ändern
> @java -jar $(KTLINT_JAR) $(KOTLIN_FILES)

test:           ## Unit-Tests auf der JVM (Robolectric)
> @$(GRADLE) :app:testDebugUnitTest

build:          ## Debug-APK bauen (die signierte Release-APK baut der Release-Workflow)
> @$(GRADLE) :app:assembleDebug

schema-check:   ## Room-Schema aus dem Build muss eingecheckt sein (app/schemas)
> @changes=$$(git status --porcelain -- app/schemas); \
> if [ -n "$$changes" ]; then echo "Room-Schema geändert, app/schemas committen:"; echo "$$changes"; exit 1; fi

check:          ## alles, was vor einem PR grün sein muss; Ausgabe nur bei Fehlern
> @log=$$(mktemp); for t in $(CHECKS); do \
>   if $(MAKE) --no-print-directory $$t >$$log 2>&1; then echo "ok   $$t"; \
>   else echo "FAIL $$t"; tail -n 60 $$log; rm -f $$log; exit 1; fi; \
> done; rm -f $$log

format:         ## Kotlin-Dateien automatisch formatieren
> @java -jar $(KTLINT_JAR) --format $(KOTLIN_FILES)
