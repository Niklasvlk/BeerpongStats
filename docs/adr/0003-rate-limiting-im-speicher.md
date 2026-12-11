# 0003: Rate Limiting im Speicher statt in einem externen Speicher

- **Status:** Angenommen
- **Datum:** 2026-10 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Seit die App für Fremde offen ist, müssen Login, Registrierung und das Annehmen von Einladungen gegen Durchprobieren
geschützt werden. Die App läuft als eine einzige Instanz.

## Entscheidung

- Ein eigener `RateLimitFilter` mit `SlidingWindowLimiter` zählt im Speicher der Instanz.
- Gezählt wird pro Client-Adresse (IPv6 pro `/64`-Netz), zusätzlich beim Login pro Benutzername, unabhängig von der
  Adresse.
- Die Grenzen pro Adresse sind großzügig, weil sich auf Partys und im Mobilfunk viele Leute eine Adresse teilen.
  Gezieltes Raten gegen einen Account bremst die Grenze pro Benutzername.
- Alles ist über `beerpong.rate-limit.*` einstellbar und abschaltbar.

## Verworfene Alternativen

- **Redis oder Datenbank als Zähler:** nötig erst bei mehreren Instanzen; jetzt nur zusätzlicher Betrieb.
- **Bucket4j:** gute Bibliothek, für drei Endpoints mit festen Fenstern aber mehr Abhängigkeit als Nutzen.

## Folgen

- Die Zähler gelten nur für die laufende Instanz und beginnen nach jedem Neustart von vorn.
- **Wird die App auf mehrere Instanzen skaliert, muss diese Entscheidung neu getroffen werden.**
- Hinter einem Proxy hängt alles daran, dass die echte Client-Adresse aus `X-Forwarded-For` erkannt wird
  (`server.forward-headers-strategy=native`). Sonst teilen sich alle Besucher einen Zähler.
