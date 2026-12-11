## Was und warum

<!-- Kurz: Was ändert sich, und warum? Zugehöriges Issue verlinken, z. B. "Closes #123". -->

## Art der Änderung

- [ ] Feature
- [ ] Bugfix
- [ ] Refactoring (Verhalten bleibt gleich)
- [ ] Doku, CI oder Abhängigkeiten

## Checkliste

<!-- Nur die Abschnitte abhaken, die zur Art der Änderung passen. Nicht Zutreffendes darf stehen bleiben. -->

**Immer**
- [ ] Tests laufen lokal grün (Backend mit laufendem Docker, sonst werden die Integrationstests still übersprungen)

**Feature oder Bugfix**
- [ ] Neue oder angepasste Tests decken das geänderte Verhalten ab
- [ ] `docs/architecture.md` ist aktuell (Regeln, Rechte, Datenmodell, Endpoints), falls betroffen
- [ ] Schemaänderung als neue Flyway-Migration, keine bestehende Migration geändert

**Refactoring**
- [ ] Bestehende Tests laufen unverändert grün, inklusive `ArchitectureTest`
- [ ] `docs/architecture.md` ist aktuell, falls sich Pakete oder Abhängigkeiten verschoben haben

**Betrieb und Entscheidungen**
- [ ] `docs/deployment.md` ist aktuell, falls es neue Umgebungsvariablen oder Deploy-Schritte gibt
- [ ] Neues ADR in `docs/adr/`, falls eine grundlegende Entscheidung getroffen wurde
