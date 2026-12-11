# 0002: Das Datenbankschema verwaltet Flyway, Hibernate prüft nur

- **Status:** Angenommen
- **Datum:** 2026-10 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Anfangs legte Hibernate das Schema selbst an (`ddl-auto` aus einer Umgebungsvariable), ergänzt um eine
`schema-postgresql.sql` für Indizes. Hibernate kann so keine Daten umbauen, keine partiellen oder funktionalen Indizes
(`lower(name)`) sauber pflegen, und welche Änderung wann auf der Produktions-DB landet, ist nicht nachvollziehbar. Das
Gruppen-Feature brauchte genau solche Umbauten.

## Entscheidung

- Das Schema entsteht aus versionierten SQL-Migrationen in `backend/src/main/resources/db/migration/`
  (`V1__init.sql`, `V2__groups.sql`, ...).
- Hibernate läuft mit `spring.jpa.hibernate.ddl-auto=validate`: Es prüft beim Start, ob Entitäten und Schema
  zusammenpassen, und ändert nichts.
- Eine ausgelieferte Migration wird **nie mehr geändert**. Korrekturen kommen als neue Migration.

## Verworfene Alternativen

- **Hibernate `update`:** siehe Kontext.
- **Liquibase:** kann mehr (Rollbacks, XML/YAML), braucht hier aber niemand; reines SQL ist leichter zu lesen.

## Folgen

- Jede Änderung an einer Entität, die das Schema betrifft, braucht eine neue Migration, sonst startet die App nicht.
- Flyway bricht auf einer Datenbank ab, die Tabellen, aber keine Flyway-Historie hat (siehe
  [deployment.md](../deployment.md)).
- Migrationen müssen auf echtem Postgres laufen; das prüfen die Integrationstests mit Testcontainers.
