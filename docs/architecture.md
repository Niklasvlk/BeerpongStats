# Architektur

Überblick, wie BeerpongStats aufgebaut ist und warum. Setup und Befehle stehen im [README](../README.md), der Betrieb in
[deployment.md](deployment.md), einzelne Entscheidungen mit ihrer Begründung unter [adr/](adr/).

## Gesamtbild

```mermaid
flowchart LR
    Browser -->|"/ (statische Dateien)"| App
    Browser -->|"/api (JSON, Session-Cookie)"| App
    subgraph App["Spring Boot (ein Prozess, ein Docker-Image)"]
        SPA["Angular-Build unter static/"]
        API["REST-API /api"]
    end
    API --> DB[(PostgreSQL)]
```

- Ein einziges Deployable: Das Docker-Image baut das Angular-Frontend, legt es nach `static/` und liefert es vom
  Spring-Boot-Backend mit aus. Frontend und API laufen also unter derselben Origin, es gibt kein CORS.
- Für unbekannte Pfade außerhalb von `/api` liefert `platform.SpaResourceResolver` die `index.html`, damit Deep-Links
  wie `/g/3/players` beim Neuladen funktionieren. Unter `/api` gibt es ein echtes 404.
- In der Entwicklung läuft das Frontend auf dem Angular-Dev-Server (Port 4200), der `/api` an `localhost:8080` weiterleitet
  (`frontend/proxy.conf.json`).

## Backend: fachliche Bereiche

Der Code ist nach fachlichen Bereichen geschnitten, nicht nach technischen Schichten
([ADR 0004](adr/0004-schnitt-nach-fachlichen-bereichen.md)). Paket-Wurzel ist `de.niklasvoelker.beerpongstats`.

| Bereich | Inhalt |
|---|---|
| `account` | Accounts (`AppUser`), Registrierung, Login, Account löschen, Anbindung an Spring Security |
| `group` | Gruppen (`PongGroup`), Spieler und Mitgliedschaften (`Player`, `Role`), Zugriffsprüfung, Limits |
| `invitation` | Einladungslinks: erzeugen, Vorschau, annehmen, widerrufen |
| `match` | Matches eintragen und abfragen, Statistiken der Spieler fortschreiben |
| `platform` | Technischer Querschnitt ohne Fachlichkeit: Security-Kette, CSRF, Rate Limiting, SPA-Auslieferung |
| `devdata` | Testdaten für die lokale Entwicklung, nur mit Profil `dev` aktiv (siehe README). Nutzt alle Bereiche, wird von keinem genutzt |

Im Root-Paket liegen nur `BeerpongStatsApplication` und `ApiExceptionHandler`, die alle Bereiche kennen dürfen.

### Abhängigkeitsrichtung

```mermaid
flowchart LR
    invitation --> group
    match --> group
    group --> account
    invitation --> account
    match --> account
    account --> platform
    group --> platform
    invitation --> platform
    match --> platform
```

Abhängigkeiten zeigen nur in diese Richtung, Zyklen sind damit ausgeschlossen. Muss ein unterer Bereich etwas in einem
oberen auslösen, geht das über ein Event (siehe [Löschen über Events](#löschen-über-events)).

### Aufbau innerhalb eines Bereichs

Jeder Bereich außer `platform` hat dieselben Unterpakete:

| Paket | Inhalt |
|---|---|
| `api` | REST-Controller (und was nur das Web betrifft, z. B. Interceptors) |
| `api.dto` | Request- und Response-Records der API |
| `service` | Fachlogik, Transaktionen, Events |
| `model` | JPA-Entitäten und Enums |
| `repository` | Spring-Data-Repositories |
| `exception` | Fachliche Exceptions |

Erlaubt ist `api → service → repository → model`; Schichten überspringen ist in Ordnung, rückwärts nicht.
`account` hat zusätzlich `security` für die Anbindung an Spring Security.

### Abgesichert durch `ArchitectureTest`

Die Regeln oben sind kein frommer Wunsch: `backend/src/test/java/.../ArchitectureTest.java` (ArchUnit) prüft die
Richtung zwischen den Bereichen, die Schichten innerhalb und dass jede Klasse in einem bekannten Paket liegt. Wer einen
neuen Bereich anlegt, muss ihn dort eintragen, sonst schlägt der Test fehl.

## Querschnittsthemen

### Authentifizierung und CSRF

- Login per Benutzername und Passwort, danach eine **Server-Session** (Cookie `JSESSIONID`, `SameSite=Lax`).
  Kein JWT ([ADR 0006](adr/0006-session-login-mit-csrf-cookie.md)).
- Passwörter liegen als BCrypt-Hash in `app_user`. Mindestens 8 Zeichen, höchstens 72 Bytes (Grenze von BCrypt).
- Konfiguration in `platform.SecurityConfig`: Alles unter `/api/**` braucht einen Login. Ausnahmen sind nur
  `POST /api/auth/login`, `/register`, `/logout` und `GET /api/invitations/{token}` (Vorschau einer Einladung).
  Alles außerhalb von `/api` (das Frontend) ist offen.
- CSRF-Schutz mit Cookie: Das Backend setzt `XSRF-TOKEN` (lesbar für JavaScript), Angulars `HttpClient` schickt den
  Wert als Header `X-XSRF-TOKEN` zurück. `platform.CsrfCookieFilter` sorgt dafür, dass das Cookie bei jeder Antwort
  gesetzt ist.
- Ohne Login liefert die API `401` (kein Redirect auf eine Login-Seite).

### Zugriff auf Gruppen

Das größte Risiko der App ist, dass Daten einer Gruppe in einer anderen sichtbar werden. Dagegen gibt es drei Ebenen:

1. **Prüfung am Pfad:** `group.api.GroupAccessInterceptor` hängt an `/api/groups/{groupId}/**` und lässt nur Mitglieder
   durch (`GroupAccess.requireMember`). Ein neuer Endpoint unter diesem Pfad ist automatisch geschützt.
2. **Admin-Rechte:** Admin-Endpoints rufen zusätzlich `GroupAccess.requireAdmin` auf (sonst `403`).
3. **Repositories:** Alle Abfragen nehmen die `groupId` als Parameter. Auch wenn eine Prüfung fehlt, liefert eine Abfrage
   nichts aus fremden Gruppen.

Nicht-Mitglieder bekommen `404` statt `403`, damit sich Gruppen-IDs nicht durchprobieren lassen. Belegt wird das von
`integration/GroupIsolationTest`.

### Löschen über Events

Gruppen und Accounts werden über synchrone Spring-Events gelöscht, damit die Abhängigkeitsrichtung erhalten bleibt
([ADR 0005](adr/0005-loeschen-ueber-synchrone-events.md)):

| Event | Ausgelöst von | Verarbeitet von |
|---|---|---|
| `AccountDeletionRequested` | `UserService` | `GroupService` (Mitgliedschaften lösen, ggf. Gruppe löschen oder ablehnen, wenn letzter Admin) |
| `GroupDeletionRequested` | `GroupService` | `MatchService`, `InvitationService` (eigene Daten der Gruppe löschen) |

Die Listener laufen in derselben Transaktion. Wirft einer eine Exception, wird das ganze Löschen zurückgerollt.

### Rate Limiting

`platform.ratelimit.RateLimitFilter` sitzt vor der CSRF-Prüfung und begrenzt `POST` auf Login, Registrierung und
Einladung annehmen pro Client-Adresse (IPv6 pro `/64`-Netz). Zusätzlich sperrt der Login einen Benutzernamen nach zu
vielen Fehlversuchen, unabhängig von der Adresse. Der Zustand liegt im Speicher
([ADR 0003](adr/0003-rate-limiting-im-speicher.md)). Grenzen siehe Konfiguration im README.

### Fehlerantworten

`ApiExceptionHandler` übersetzt Exceptions in JSON nach RFC 9457 (`ProblemDetail`). Das Frontend zeigt das Feld
`detail` direkt an; Meldungen sind deshalb deutsch und für Endnutzer formuliert.

| Status | Bedeutung |
|---|---|
| 400 | Ungültige Eingabe |
| 401 | Nicht eingeloggt oder Login falsch |
| 403 | Eingeloggt und Mitglied, aber kein Admin |
| 404 | Nicht gefunden, auch: keine Mitgliedschaft in der Gruppe |
| 409 | Konflikt (Name vergeben, letzter Admin, Limit erreicht, doppeltes Match) |
| 410 | Einladung ungültig (unbekannt, abgelaufen, widerrufen, aufgebraucht: immer dieselbe Antwort) |
| 429 | Rate Limit, mit Header `Retry-After` |

## Datenmodell

Das Schema verwaltet Flyway (`backend/src/main/resources/db/migration/`), Hibernate prüft es nur
([ADR 0002](adr/0002-schema-mit-flyway.md)).

```mermaid
erDiagram
    app_user ||--o{ player : "ist Mitglied als"
    pong_group ||--o{ player : hat
    pong_group ||--o{ match : hat
    pong_group ||--o{ invitation : hat
    player ||--o{ match : "spielt (winner1/2, loser1/2)"

    app_user {
        bigint id PK
        varchar username "eindeutig, ohne Groß-/Kleinschreibung"
        varchar password "BCrypt"
    }
    pong_group {
        bigint id PK
        varchar name
    }
    player {
        bigint id PK
        bigint group_id FK
        bigint user_id FK "NULL = ehemaliges Mitglied"
        varchar name "eindeutig je Gruppe"
        varchar role "ADMIN oder MEMBER"
        int wins
        int losses
    }
    match {
        bigint id PK
        bigint group_id FK
        bigint winner1_id FK
        bigint loser1_id FK
        timestamp played_at
    }
    invitation {
        bigint id PK
        bigint group_id FK
        varchar token_hash "SHA-256, Token selbst nie gespeichert"
        timestamp expires_at
        int max_uses
        int uses
    }
```

- Ein `Player` ist **die Mitgliedschaft eines Accounts in einer Gruppe** mit Anzeigename, Rolle und Statistik
  ([ADR 0001](adr/0001-player-als-mitgliedschaft.md)). Wer austritt oder seinen Account löscht, bleibt als Spieler mit
  `user_id = NULL` stehen, damit alte Matches lesbar bleiben.
- Alle Gruppen liegen in denselben Tabellen, getrennt über `group_id`.
- Die Statistik (`wins`, `losses`, `win_rate`, `avg_cups`) wird beim Eintragen eines Matches auf dem Spieler
  fortgeschrieben, nicht bei jeder Abfrage berechnet.
- Einladungs-Token: 32 zufällige Bytes, URL-sicher kodiert; in der Datenbank liegt nur der SHA-256-Hash. `uses` wird
  atomar hochgezählt, damit parallele Annahmen `max_uses` nicht überschreiten.

## Rollen und fachliche Regeln

### Wer darf was?

| Aktion | Nicht eingeloggt | Eingeloggt, kein Mitglied | MEMBER | ADMIN |
|---|---|---|---|---|
| Registrieren, einloggen | ja | – | – | – |
| Gruppe anlegen (wird dort ADMIN) | nein | ja | ja | ja |
| Vorschau einer Einladung (Gruppenname, Mitgliederzahl) | ja, mit Link | ja, mit Link | – | – |
| Einladung annehmen | nein | ja | – (409) | – (409) |
| Spieler, Matches, Leaderboard lesen | nein | nein (404) | ja | ja |
| Match eintragen | nein | nein (404) | ja | ja |
| Mitgliederliste sehen | nein | nein (404) | ja | ja |
| Gruppe verlassen | – | – | ja | ja, außer als letzter Admin |
| Einladungen erstellen, auflisten, widerrufen | nein | nein (404) | nein (403) | ja |
| Rolle ändern, Mitglied entfernen | nein | nein (404) | nein (403) | ja |
| Gruppe umbenennen, löschen | nein | nein (404) | nein (403) | ja |

### Regeln

**Mitgliedschaft und Austritt**
- Wer eine Gruppe verlässt, entfernt wird oder seinen Account löscht, bleibt als Spieler ohne Account
  (`user_id = NULL`, Rolle `MEMBER`) mit Name und Statistik stehen, damit alte Matches lesbar bleiben.
- Verlässt das **letzte Mitglied** die Gruppe (oder löscht seinen Account), wird die Gruppe samt Matches, Spielern und
  Einladungen gelöscht.
- Wer zurückkommt, bekommt einen **neuen** Spieler und braucht dafür einen freien Namen. Entfernte Mitglieder können
  mit einem noch gültigen Link wieder beitreten.

**Admins**
- Jede Gruppe braucht mindestens einen Admin. Der **letzte Admin** kann sich nicht herabstufen und die Gruppe nicht
  verlassen, solange es weitere Mitglieder gibt; er muss erst jemanden befördern oder die Gruppe löschen. Dasselbe
  gilt beim Löschen des Accounts: Es wird dann mit einer Meldung abgelehnt.
- Admins können nicht direkt entfernt werden, sie müssen erst zum Mitglied herabgestuft werden. Sich selbst entfernt
  man über „Gruppe verlassen“, nicht über „Mitglied entfernen“.
- Spieler ohne Account können keine Rolle bekommen.
- Gleichzeitige Änderungen beim letzten Admin sind nicht gesperrt ([ADR 0007](adr/0007-keine-sperre-bei-letztem-admin.md)).

**Namen**
- Benutzernamen sind global eindeutig, unabhängig von Groß-/Kleinschreibung.
- Anzeigenamen sind nur innerhalb einer Gruppe eindeutig (ebenfalls ohne Groß-/Kleinschreibung). Ohne Angabe wird der
  Benutzername genommen.

**Einladungen**
- Standardmäßig 7 Tage gültig, höchstens 30 Tage; optional eine Höchstzahl an Nutzungen (1 bis 100).
- Der Link wird nur direkt nach dem Erstellen im Klartext angezeigt, danach ist er nicht mehr abrufbar.
- Unbekannt, abgelaufen, widerrufen oder aufgebraucht: immer dieselbe Antwort (`410`), damit sich nichts über
  fremde Links herausfinden lässt.
- Bereits Mitglied oder Name vergeben: `409`.

**Limits** (einstellbar, siehe README)
- Ein Account kann in höchstens 20 Gruppen Mitglied sein, eine Gruppe hat höchstens 100 Mitglieder mit Account.
  Spieler ohne Account zählen nicht mit.
- Ein Beitritt sperrt die Gruppenzeile (`SELECT ... FOR UPDATE`), damit parallele Beitritte die Obergrenze nicht
  überschreiten.

Was bewusst noch fehlt (Platzhalter-Spieler, Passwort-Reset, Rechte beim Eintragen von Matches, ...), steht als
[Issue auf GitHub](https://github.com/Niklasvlk/BeerpongStats/issues).

## Frontend

Angular (Standalone-Komponenten, Signals, Vitest) unter `frontend/src/app/`:

| Ordner | Inhalt |
|---|---|
| `api/` | Ein Service pro API-Bereich (`auth-api.ts`, `group-api.ts`, ...) und die Typen in `models.ts` |
| `guards/` | `authGuard` (Login nötig), `groupGuard` (Mitglied der Gruppe), `startGuard` (leitet von `/` in die letzte Gruppe) |
| `pages/` | Eine Seite pro Route, gruppiert nach Thema |
| `shared/` | Kleine Hilfen und Bausteine, die mehrere Seiten nutzen |

Alles einer Gruppe liegt unter `/g/:groupId/...`; die Gruppen-ID kommt per Input-Binding in die Seiten. Nach dem Login
führt `?returnUrl=` zurück zur ursprünglichen Seite (nur Pfade innerhalb der App). Die Routen stehen in `app.routes.ts`.

## Tests

| Ebene | Wo | Hinweis |
|---|---|---|
| Unit-Tests Services | `backend/src/test/.../<bereich>/service` | Mit Mocks, ohne Datenbank |
| Controller- und Security-Tests | `ApiControllerTest`, `GroupManagementApiControllerTest`, ... | MockMvc |
| Integrationstests | `backend/src/test/.../integration` | Testcontainers mit echtem Postgres. **Ohne laufendes Docker werden sie still übersprungen.** |
| Architekturtest | `ArchitectureTest` | ArchUnit, siehe oben |
| Frontend | `*.spec.ts` | Vitest mit jsdom |

Die CI (`.github/workflows/ci.yml`) baut und testet Backend und Frontend bei jedem PR und Push auf `main`, inklusive
Prettier-Check. Der Docker-Build läuft separat (`docker.yml`), in PRs nur bei Änderungen am Build.
