# Architecture Decision Records (ADRs)

Hier stehen Entscheidungen, die das Projekt prägen und deren Grund man später nicht mehr aus dem Code ablesen kann.
Ein ADR beantwortet: Was war die Lage, was haben wir entschieden, was folgt daraus?

## Wann ein neues ADR?

Wenn eine Entscheidung schwer rückgängig zu machen ist, mehrere Bereiche betrifft oder bewusst eine naheliegende
Alternative verwirft. Kleinigkeiten gehören in einen Code-Kommentar oder die PR-Beschreibung.

## So geht's

1. [`template.md`](template.md) kopieren nach `NNNN-kurzer-titel.md` (nächste freie Nummer).
2. Kurz halten: eine Bildschirmseite reicht meist.
3. Im selben PR wie die Änderung einreichen, die die Entscheidung umsetzt.
4. Ein angenommenes ADR wird nicht umgeschrieben. Ändert sich die Entscheidung, gibt es ein neues ADR, und das alte
   bekommt den Status „Ersetzt durch NNNN“.

## Übersicht

| Nr. | Entscheidung | Status |
|---|---|---|
| [0001](0001-player-als-mitgliedschaft.md) | Ein `Player` ist die Mitgliedschaft eines Accounts in einer Gruppe | Angenommen |
| [0002](0002-schema-mit-flyway.md) | Das Datenbankschema verwaltet Flyway, Hibernate prüft nur | Angenommen |
| [0003](0003-rate-limiting-im-speicher.md) | Rate Limiting im Speicher statt in einem externen Speicher | Angenommen |
| [0004](0004-schnitt-nach-fachlichen-bereichen.md) | Backend nach fachlichen Bereichen schneiden, abgesichert mit ArchUnit | Angenommen |
| [0005](0005-loeschen-ueber-synchrone-events.md) | Gruppen und Accounts über synchrone Events löschen | Angenommen |
| [0006](0006-session-login-mit-csrf-cookie.md) | Login mit Server-Session und CSRF-Cookie statt Token | Angenommen |
| [0007](0007-keine-sperre-bei-letztem-admin.md) | Gleichzeitige Änderungen beim „letzten Admin“ werden nicht gesperrt | Angenommen |

Die Entscheidungen 0001 bis 0007 wurden im Dezember 2026 nachträglich aufgeschrieben; getroffen wurden sie beim
Gruppen-Feature und beim anschließenden Umbau. Den ursprünglichen Umsetzungsplan des Gruppen-Features gibt es nur noch
in der Git-Historie: [`docs/groups-plan.md` (Stand f79cd2b)](https://github.com/Niklasvlk/BeerpongStats/blob/f79cd2b28c159b339e0aaf279e1c9ace774246cf/docs/groups-plan.md).
