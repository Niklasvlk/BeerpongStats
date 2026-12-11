# 0005: Gruppen und Accounts über synchrone Events löschen

- **Status:** Angenommen
- **Datum:** 2026-12-04 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Wird eine Gruppe gelöscht, müssen vorher ihre Matches und Einladungen weg (Fremdschlüssel). Matches und Einladungen
liegen aber in Bereichen, die `group` nach [0004](0004-schnitt-nach-fachlichen-bereichen.md) nicht kennen darf.
Dasselbe gilt für `account`, wenn ein Account gelöscht wird und Mitgliedschaften gelöst werden müssen.

## Entscheidung

- Der löschende Bereich veröffentlicht ein Event (`AccountDeletionRequested`, `GroupDeletionRequested`), die anderen
  Bereiche hören mit `@EventListener` darauf.
- Die Listener laufen **synchron in derselben Transaktion** (`Propagation.MANDATORY`). Eine Exception in einem Listener
  rollt das ganze Löschen zurück; so kann `GroupService` das Löschen eines Accounts ablehnen, solange er letzter Admin
  einer Gruppe mit weiteren Mitgliedern ist.

## Verworfene Alternativen

- **Direkter Aufruf** von `MatchService` aus `GroupService`: verletzt die Abhängigkeitsrichtung.
- **`ON DELETE CASCADE` in der Datenbank:** Löschregeln wären im Schema versteckt, und fachliche Prüfungen
  (letzter Admin) gingen so nicht.
- **Asynchrone Events oder `@TransactionalEventListener(AFTER_COMMIT)`:** hätte zu halb gelöschten Daten führen können.

## Folgen

- Wer einem Bereich neue Daten mit Fremdschlüssel auf Gruppe oder Spieler gibt, muss einen Listener für
  `GroupDeletionRequested` schreiben, sonst schlägt das Löschen am Fremdschlüssel fehl.
- Der Ablauf ist weniger direkt lesbar; die Tabelle in [architecture.md](../architecture.md#löschen-über-events) zeigt,
  wer auf was hört.
