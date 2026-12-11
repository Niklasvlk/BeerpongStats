# 0006: Login mit Server-Session und CSRF-Cookie statt Token

- **Status:** Angenommen
- **Datum:** 2026-10 (nachträglich aufgeschrieben 2026-12-11)

## Kontext

Frontend und API werden vom selben Server unter derselben Origin ausgeliefert. Es gibt nur diesen einen Client.

## Entscheidung

- Login per Benutzername und Passwort, danach eine Server-Session (`JSESSIONID`, `HttpOnly`, `SameSite=Lax`).
- CSRF-Schutz über das Cookie `XSRF-TOKEN`, das Angular automatisch als Header `X-XSRF-TOKEN` zurückschickt.
- Ohne Login antwortet die API mit `401`, das Frontend leitet selbst auf `/login` um.

## Verworfene Alternativen

- **JWT im `localStorage` oder als Bearer-Token:** für Mobile-Apps oder fremde Clients sinnvoll; hier nur zusätzliche
  Fragen (Ablauf, Widerruf, Speicherort, XSS-Risiko) ohne Nutzen.
- **OAuth/Login über Google & Co.:** würde Daten an Dritte geben und einen Vertrag mit einem Anbieter brauchen.

## Folgen

- Logout und Account-Löschen beenden die Session sofort serverseitig.
- Sessions liegen im Speicher der Instanz: Ein Neustart meldet alle ab, und mehrere Instanzen bräuchten geteilte
  Sessions (z. B. Spring Session mit JDBC).
- Kommt ein zweiter Client (z. B. eine App), muss die Entscheidung neu bewertet werden.
