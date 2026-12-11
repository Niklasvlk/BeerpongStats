# 0004: Backend nach fachlichen Bereichen schneiden, abgesichert mit ArchUnit

- **Status:** Angenommen
- **Datum:** 2026-12-04 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Das Backend war nach technischen Schichten geschnitten (`api/`, `service/`, `model/`, `repository/`, `config/`).
Mit Accounts, Gruppen und Einladungen wurden diese Pakete groß, und man sah nicht mehr, was fachlich zusammengehört
oder wer wen kennen darf.

## Entscheidung

- Fünf Bereiche: `account`, `group`, `invitation`, `match`, `platform` (technischer Querschnitt).
- Feste Richtung: `invitation`/`match` → `group` → `account` → `platform`.
- Jeder fachliche Bereich hat dieselben Unterpakete `api`, `api.dto`, `service`, `model`, `repository`, `exception`,
  auch wenn einige noch klein sind. Das macht neue Bereiche vorhersehbar und lässt Platz zum Wachsen.
- `ArchitectureTest` (ArchUnit) prüft Richtung und Schichten bei jedem Build.

## Verworfene Alternativen

- **Schichten beibehalten:** siehe Kontext.
- **Nur `api`, `service`, `model` je Bereich:** weniger Pakete, aber Repositories und Exceptions hätten keinen festen Ort.
- **Spring Modulith:** bringt Events und Modultests mit, für fünf Pakete aber eine weitere Abhängigkeit; ArchUnit reicht.

## Folgen

- Muss ein unterer Bereich etwas in einem oberen auslösen, geht das nicht direkt, sondern über Events
  (siehe [0005](0005-loeschen-ueber-synchrone-events.md)).
- Ein neuer Bereich muss in `ArchitectureTest` eingetragen werden, sonst schlägt der Test fehl.
- Das Frontend ist bewusst noch nicht nach Features geschnitten; das kommt erst, wenn es deutlich wächst.
