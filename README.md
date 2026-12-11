# BeerpongStats

Statistik-App für Beerpong: Spieler, Matches und ein Leaderboard.

- **Backend:** Spring Boot 4 (Java 21), PostgreSQL, REST-API unter `/api` (`backend/`)
- **Frontend:** Angular (`frontend/`), wird in Produktion vom Backend mit ausgeliefert

## Dokumentation

| Dokument | Inhalt |
|---|---|
| [docs/architecture.md](docs/architecture.md) | Aufbau von Backend und Frontend, Security, Datenmodell, Tests |
| [docs/adr/](docs/adr/) | Entscheidungen mit Begründung (Architecture Decision Records) |
| [docs/deployment.md](docs/deployment.md) | Build, Umgebungsvariablen, Migrationen, Betrieb, Checkliste vor dem Livegang |
| [CLAUDE.md](CLAUDE.md) | Kurzanleitung für Claude Code: Befehle, Konventionen, Stolperfallen |

## Produktion / alles in Docker

```bash
docker compose up --build
```

Das Docker-Image baut zuerst das Frontend (Node), kopiert es nach `static/` und baut dann das Backend.
Danach ist alles unter http://localhost:8080 erreichbar.

## Entwicklung

Backend (braucht eine laufende Postgres-DB, z. B. `docker compose up -d db`):

```bash
cd backend
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/beerpongdb \
SPRING_DATASOURCE_USERNAME=beerpong \
SPRING_DATASOURCE_PASSWORD=beerpong123 \
./gradlew bootRun
```

### Testdaten

Mit dem Profil `dev` legt das Backend beim Start in einer **leeren** Datenbank Testdaten an (gibt es schon einen
Account, passiert nichts):

- 8 Accounts, alle mit dem Passwort `beerpong123`
- Gruppe „WG Kickers“: `anna` (Admin), `ben`, `clara`, `david`
- Gruppe „Stammtisch“: `emma` (Admin), `felix`, `greta`, `hannes`
- je ein 2v2-Match pro Gruppe

```bash
cd backend
SPRING_PROFILES_ACTIVE=dev \
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/beerpongdb \
SPRING_DATASOURCE_USERNAME=beerpong \
SPRING_DATASOURCE_PASSWORD=beerpong123 \
./gradlew bootRun
```

Von vorn beginnen: `docker compose down -v` löscht die Datenbank samt Volume, danach `docker compose up -d db`.

Frontend (Dev-Server mit Proxy von `/api` auf `localhost:8080`):

```bash
cd frontend
npm install
npm start
```

Dann http://localhost:4200 öffnen.

## Konfiguration

Die Werte stehen in `backend/src/main/resources/application.properties` und lassen sich wie jede Spring-Property über
Umgebungsvariablen überschreiben (z. B. `BEERPONG_RATE_LIMIT_LOGIN_PER_MINUTE=20`).

| Property | Standard | Bedeutung |
|---|---|---|
| `beerpong.limits.max-groups-per-user` | 20 | Gruppen, in denen ein Account Mitglied sein kann |
| `beerpong.limits.max-members-per-group` | 100 | Mitglieder (Spieler mit Account) einer Gruppe |
| `beerpong.rate-limit.enabled` | true | Rate Limiting an oder aus |
| `beerpong.rate-limit.login-per-minute` | 20 | Login-Versuche pro Minute und Client-Adresse |
| `beerpong.rate-limit.register-per-hour` | 40 | Registrierungen pro Stunde und Client-Adresse |
| `beerpong.rate-limit.join-per-minute` | 20 | Beitritte über Einladungslinks pro Minute und Client-Adresse |
| `beerpong.rate-limit.failed-logins-per-username` | 10 | Falsche Passwörter pro 15 Minuten und Benutzername, von jeder Adresse |

Die Grenzen pro Adresse sind großzügig, weil sich auf einer Party oder im Mobilfunk viele Leute eine Adresse teilen. Das
gezielte Raten gegen einen Account bremst die Sperre pro Benutzername, unabhängig von der Adresse.

Das Rate Limiting zählt im Speicher: Es gilt nur für die laufende Instanz und beginnt nach einem Neustart von vorn.
Hinter einem Proxy (z. B. Render) zählt es nach der Adresse aus `X-Forwarded-For`; dafür muss
`server.forward-headers-strategy=native` gesetzt sein (ist es). Passwörter müssen mindestens 8 Zeichen lang sein
(höchstens 72 Bytes, mehr verarbeitet BCrypt nicht).

## Tests

```bash
cd backend && ./gradlew test
cd frontend && npm test
```

Die Integrationstests im Backend nutzen Testcontainers und brauchen ein laufendes Docker. Ohne Docker werden sie
übersprungen, der Build bleibt trotzdem grün.
