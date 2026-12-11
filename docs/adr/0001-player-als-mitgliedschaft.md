# 0001: Ein `Player` ist die Mitgliedschaft eines Accounts in einer Gruppe

- **Status:** Angenommen
- **Datum:** 2026-10 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Vor dem Gruppen-Feature war ein `Player` zugleich Login und Spieler mit Statistik. Mit Gruppen kann ein Mensch in
mehreren Gruppen spielen, mit eigenem Namen und eigener Statistik je Gruppe. `Match` und die Statistiklogik hingen
bereits am `Player`.

## Entscheidung

- Der Login wird eine eigene Entität `AppUser` (Tabelle `app_user`), global eindeutiger Benutzername.
- `Player` bleibt „Spieler in einer Gruppe“: Anzeigename (eindeutig je Gruppe), Rolle (`ADMIN`/`MEMBER`), Statistik,
  dazu `group_id` und ein **optionales** `user_id`.
- `user_id = NULL` heißt: Der Spieler hat keinen Account (mehr), etwa nach Austritt oder Account-Löschung.

## Verworfene Alternativen

- **Eigene Tabelle `membership` zwischen Account und Gruppe, `Player` nur für Statistik:** sauberer getrennt, hätte
  aber `Match`, Statistik und Frontend-Modelle stark verändert, ohne heute einen Nutzen zu bringen.
- **Ausgetretene Spieler löschen:** geht nicht, Matches verweisen per Fremdschlüssel auf sie und sollen lesbar bleiben.

## Folgen

- Matches, Statistik und die Antwort-DTOs blieben beim Umbau fast unverändert.
- Ehemalige Mitglieder stehen weiter mit ihrem Namen in der Gruppe. Das steht so in der Datenschutzerklärung; eine
  Anonymisierung beim Account-Löschen wäre eine offene Produktfrage.
- Das Modell trägt bereits spätere Platzhalter-Spieler ohne Account.
- „Mitglied“ heißt im Code: `Player` mit `user_id IS NOT NULL`; `memberCount` zählt nur diese.
