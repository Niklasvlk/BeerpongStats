# BeerpongStats

Statistik-App für Beerpong-Gruppen: Spring Boot 4 (Java 21) + PostgreSQL in `backend/`, Angular in `frontend/`,
ausgeliefert als ein Docker-Image.

Bevor du etwas Größeres änderst, lies:
- [docs/architecture.md](docs/architecture.md): Bereiche, Abhängigkeitsrichtung, Security, Datenmodell
- [docs/adr/](docs/adr/): getroffene Entscheidungen und warum
- [docs/deployment.md](docs/deployment.md): Build, Umgebungsvariablen, Migrationen, Betrieb

## Befehle

```bash
cd backend && ./gradlew test          # Backend-Tests inkl. ArchitectureTest
cd backend && ./gradlew build         # wie die CI
cd frontend && npm test -- --watch=false
cd frontend && npx prettier --check src   # die CI bricht bei Formatfehlern ab
cd frontend && npm run build
docker compose up -d db               # lokale Postgres für bootRun
```

## Stolperfallen

- **Integrationstests (`backend/src/test/.../integration`) brauchen laufendes Docker.** Ohne Docker werden sie still
  übersprungen und der Build ist trotzdem grün. Vor der Aussage „alle Tests grün“ prüfen, ob sie gelaufen sind.
- **Schemaänderungen nur über eine neue Flyway-Migration** (`backend/src/main/resources/db/migration/V<n>__...sql`).
  Bestehende Migrationen nie ändern. Hibernate läuft mit `ddl-auto=validate`.
- **Neue Pakete müssen in `ArchitectureTest` eingeordnet werden**, sonst schlägt er fehl.
- Endpoints einer Gruppe gehören unter `/api/groups/{groupId}/...`; dort prüft `GroupAccessInterceptor` die
  Mitgliedschaft automatisch. Admin-Aktionen rufen zusätzlich `GroupAccess.requireAdmin` auf. Repository-Abfragen
  nehmen immer die `groupId`.
- Neue Daten mit Fremdschlüssel auf Gruppe oder Spieler brauchen einen Listener für `GroupDeletionRequested`.

## Konventionen

- **Sprache:** Code-Bezeichner und Commit-Messages englisch; Kommentare, Doku und Fehlermeldungen an Nutzer deutsch.
- **Kommentare** erklären das Warum, nicht das Was.
- **Backend-Pakete:** je Bereich `api`, `api.dto`, `service`, `model`, `repository`, `exception`.
- **Fehler** als Exception aus `<bereich>.exception`, in `ApiExceptionHandler` auf einen HTTP-Status abgebildet
  (`ProblemDetail`). Das Feld `detail` sieht der Nutzer direkt.
- **Frontend:** Standalone-Komponenten und Signals, ein API-Service pro Bereich in `src/app/api/`, Format mit Prettier.
- **Commits:** Conventional Commits, z. B. `feat(backend): ...`, `fix(frontend): ...`, `ci: ...`, `docs: ...`.
  Branches: `feature/`, `fix/`, `refactor/`, `chore/`, `ci/`, `docs/`. Das Präfix bestimmt das Label des PRs
  (`.github/labeler.yml`).
- **Pull Requests:** Beschreibung nach `.github/pull_request_template.md` ausfüllen, zutreffende Checkboxen abhaken.
- **Doku pflegen:** Ändert sich etwas aus `docs/architecture.md` oder `docs/deployment.md`, im selben PR anpassen.
  Neue grundlegende Entscheidung → neues ADR nach `docs/adr/template.md`.
