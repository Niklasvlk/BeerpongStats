# 0007: Gleichzeitige Änderungen beim „letzten Admin“ werden nicht gesperrt

- **Status:** Angenommen
- **Datum:** 2026-10 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Eine Gruppe braucht immer einen Admin, und das letzte Mitglied nimmt die Gruppe beim Gehen mit. Geprüft wird das per
Zählabfrage vor der Änderung. Verlassen zwei Admins genau gleichzeitig die Gruppe, könnten beide die Prüfung bestehen.

## Entscheidung

Diese Fälle werden nicht mit Sperren abgesichert. Bei Beitritten wird die Gruppenzeile dagegen gesperrt
(`SELECT ... FOR UPDATE`), damit die Mitgliederobergrenze hält.

## Verworfene Alternativen

- **Gruppenzeile auch bei Rollenwechsel, Austritt und Account-Löschung sperren:** machbar, aber mehr Code und
  Testaufwand für einen Fall, der bei Freundesgruppen praktisch nicht vorkommt.

## Folgen

- Im seltenen Ernstfall kann eine Gruppe ohne Admin bleiben. Dann muss jemand das in der Datenbank beheben.
- Treten solche Fälle auf oder werden Gruppen größer, die Sperre nachrüsten und dieses ADR ersetzen.
