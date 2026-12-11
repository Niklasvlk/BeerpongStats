# Betrieb und Deployment

Wie die App gebaut, ausgeliefert und betrieben wird. Lokales Setup steht im [README](../README.md).

> **Bitte ergänzen:** Stellen mit „TODO“ kennt nur, wer Zugriff auf das Render-Konto hat (Dienstnamen, Region, Tarif,
> wie ein Deploy ausgelöst wird).

## Überblick

| Teil | Wo |
|---|---|
| App (Backend + Frontend) | Render, Web Service aus dem `Dockerfile` im Projektroot. TODO: Dienstname, Auto-Deploy bei Push auf `main`? |
| Datenbank | PostgreSQL. TODO: Render Postgres? Version, Tarif, Backups |
| Domain / TLS | TLS endet am Proxy von Render, die App selbst spricht HTTP. TODO: eigene Domain? |

## Build

Das `Dockerfile` baut in drei Stufen:

1. **Frontend** (`node:24-alpine`): `npm ci` und `npm run build`.
2. **Backend** (`eclipse-temurin:21-jdk`): kopiert den Angular-Build nach `src/main/resources/static` und baut mit
   `./gradlew bootJar -x test` ein ausführbares JAR. Tests laufen hier nicht, die prüft die CI vorher.
3. **Laufzeit** (`eclipse-temurin:21-jre`): startet `java -jar app.jar`.

Die CI baut das Image bei jedem Push auf `main` und in PRs, die den Build betreffen (`.github/workflows/docker.yml`),
schiebt es aber nirgendwohin.

## Umgebungsvariablen

| Variable | Pflicht | Bedeutung |
|---|---|---|
| `SPRING_DATASOURCE_URL` | ja | JDBC-URL, z. B. `jdbc:postgresql://host:5432/db` |
| `SPRING_DATASOURCE_USERNAME` | ja | DB-Benutzer |
| `SPRING_DATASOURCE_PASSWORD` | ja | DB-Passwort |
| `PORT` | nein | Port des Servers, Standard `8080`. Render setzt ihn selbst. |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | nein | Standard `validate`. **Nicht** auf `update` oder `create` setzen, das Schema verwaltet Flyway ([ADR 0002](adr/0002-schema-mit-flyway.md)). Am besten gar nicht setzen. |
| `BEERPONG_LIMITS_*`, `BEERPONG_RATE_LIMIT_*` | nein | Limits und Rate Limiting, siehe Tabelle im README |

Jede Spring-Property lässt sich so überschreiben: Punkte und Bindestriche werden zu `_`, alles groß.

## Datenbank und Migrationen

- Beim Start führt Flyway alle neuen Migrationen aus `backend/src/main/resources/db/migration/` aus, danach prüft
  Hibernate das Schema. Passt es nicht, startet die App nicht. Das ist gewollt.
- **Flyway bricht ab, wenn die Datenbank Tabellen, aber keine Tabelle `flyway_schema_history` hat**, etwa weil früher
  Hibernate das Schema angelegt hat. Dann entweder die Datenbank leeren (wenn die Daten verzichtbar sind) oder einmalig
  mit Baseline arbeiten. Nicht einfach `ddl-auto=update` setzen.
- Eine ausgelieferte Migration nie ändern, sondern eine neue `V<n>__beschreibung.sql` anlegen.
- Migrationen, die Daten verändern oder Spalten entfernen, vor dem Deploy auf einer Kopie der Produktionsdaten testen.

## Hinter dem Proxy

Render setzt einen TLS-Proxy vor die App. Damit Cookies das `Secure`-Flag bekommen, Weiterleitungen das richtige
Schema haben und das Rate Limiting die echte Adresse der Besucher sieht, wertet die App `X-Forwarded-*` aus
(`server.forward-headers-strategy=native` in `application.properties`).

Tomcat glaubt diesen Headern nur, wenn die Anfrage von einer Adresse aus `server.tomcat.remoteip.internal-proxies`
kommt (Standard: private Netze). Liegt der Proxy von Render außerhalb, sieht die App alle Besucher unter der Adresse
des Proxys, und **das Rate Limiting zählt alle gemeinsam**. Prüfen lässt sich das mit dem Smoke-Test unten.

## Eigenschaften, die man im Betrieb kennen sollte

- **Eine Instanz.** Sessions und Rate-Limit-Zähler liegen im Speicher. Ein Neustart oder Deploy meldet alle ab und setzt
  die Zähler zurück. Mehrere Instanzen gehen erst mit geteilten Sessions und einem geteilten Zähler
  ([ADR 0003](adr/0003-rate-limiting-im-speicher.md), [ADR 0006](adr/0006-session-login-mit-csrf-cookie.md)).
- **Logs:** Unerwartete Fehler loggt `ApiExceptionHandler` mit Stacktrace auf `ERROR`; die Nutzer sehen nur eine
  allgemeine Meldung.
- **Kein Health-Endpoint.** Spring Boot Actuator ist nicht eingebunden. Render kann die Startseite `/` als Health-Check
  nutzen.

## Checkliste: neue Version ausrollen

1. PR ist gemergt, CI auf `main` ist grün (inklusive Integrationstests und Docker-Build).
2. Enthält der Stand eine neue Migration? Dann ist sie gelesen und, falls sie Daten anfasst, getestet.
3. Deploy auslösen. TODO: automatisch bei Push auf `main` oder manuell in Render?
4. Logs beim Start prüfen: Flyway meldet die angewendeten Migrationen, danach `Started BeerpongStatsApplication`.
5. Kurzer Smoke-Test (unten).

## Smoke-Test

Mit zwei Accounts, am besten aus verschiedenen Netzen (z. B. WLAN und Mobilfunk):

1. Account A registrieren, Gruppe anlegen, Einladungslink erzeugen.
2. Account B registrieren, über den Link beitreten.
3. Ein Match eintragen, beide sehen es im Leaderboard.
4. Bei A mehrmals falsch einloggen, bis `429` kommt. B darf dabei **nicht** blockiert sein. Wird B mit blockiert, sieht
   die App die echten Adressen nicht (siehe [Hinter dem Proxy](#hinter-dem-proxy)).

## Vor dem Öffnen für Fremde

- **Impressum und Datenschutzerklärung:** Die Seiten `/impressum` und `/datenschutz` holen Name, Anschrift, E-Mail,
  Hosting-Anbieter und Datum aus **einer** Datei: `frontend/src/app/shared/operator.ts`. Solange dort Platzhalter in
  eckigen Klammern stehen, zeigen beide Seiten einen Entwurfs-Hinweis und markieren die offenen Stellen gelb. Der Text
  beschreibt, was die App tatsächlich speichert und setzt, ist aber keine Rechtsberatung. Kommt später ein
  Passwort-Reset per E-Mail dazu, muss die Datenschutzerklärung ergänzt werden.
- **Keine fremden Server:** Die Schrift Inter wird mit der App ausgeliefert (`@fontsource/inter`). Es werden keine
  Inhalte von fremden Servern geladen, damit keine IP-Adressen an Dritte gehen. Neue Abhängigkeiten im Frontend
  (Schriften, CDNs, Analytics) müssen das beibehalten oder die Datenschutzerklärung anpassen.
