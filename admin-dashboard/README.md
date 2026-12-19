# Dorroo Admin-Dashboard

Eigenständige Angular-Anwendung zur Verwaltung von Dorroo. Sie spricht nur mit den
Admin-Endpunkten des Backends (`/api/v1/admin/**`).

## Funktionen

- **Übersicht:** Benutzer, aktive Benutzer (Tag/Woche/Monat), Premium-Anteil, geschätzter MRR,
  Durchläufe, Erledigungsquote, Push-Abdeckung, Tagesverläufe (14–180 Tage)
- **Benutzer:** Suche, Filter (Plan, Status, inaktiv), Sortierung, CSV-Export; je Benutzer
  Routinen, Durchläufe, Sterne, Premium vergeben/verlängern/entziehen, Push senden,
  überall abmelden, sperren, Konto mit allen Daten löschen (DSGVO)
- **Monetarisierung:** Premium-Benutzer mit Ablaufdatum, Preise, Umsatz-Rechner
  (Conversion, Jahresabo-Anteil, Store-Gebühr)
- **Gutscheincodes:** Codes für X Tage Premium, max. Einlösungen, Ablaufdatum, pausieren,
  wer hat eingelöst
- **Push-Kampagnen:** Nachricht an Segmente (alle, Free, Premium, neu, inaktiv 7/30 Tage,
  ohne Routine), Empfänger vorher zählen, Verlauf
- **Nutzung & Retention:** Kohorten-Retention pro Woche, Nutzung nach Uhrzeit und Wochentag,
  Funktionsnutzung, Routinen pro Benutzer, häufige Routinen-Namen
- **Einstellungen:** Paywall-Schalter, Preise, Testphase, Free-Limits, Hinweistext,
  Mindest-App-Version (für die App unter `GET /api/v1/app-config`)
- **Protokoll:** jede Änderung aus dem Dashboard

## Anmeldung

Angemeldet wird mit einem normalen Dorroo-Konto (E-Mail und Passwort aus der App), das die
Rolle `ADMIN` hat. Die Konten aus der Backend-Variable `ADMIN_EMAILS` (kommagetrennt, Standard
`luca.stieme@outlook.de`) bekommen die Rolle automatisch. Weitere Admins vergibt man auf der
Detailseite eines Benutzers („Zum Admin machen“).

Der Dashboard-Token gilt 12 Stunden und nur für `/api/v1/admin/**`. Er wird sofort ungültig,
wenn das Konto die Admin-Rolle verliert, gesperrt oder auf allen Geräten abgemeldet wird.
Nach 5 Fehlversuchen ist der Login 15 Minuten gesperrt. Die eigene Admin-Rolle kann man sich
nicht entziehen, das eigene Konto nicht sperren oder löschen.

## Lokal starten

```bash
npm install
npm start   # http://localhost:4200, /api geht an http://localhost:8080 (proxy.conf.json)
```

Gegen das Live-Backend: in `proxy.conf.json` als `target` die Backend-URL eintragen.

## Deployment (z. B. Railway)

Eigener Service mit Root-Verzeichnis `admin-dashboard`, gebaut über das `Dockerfile`.
nginx liefert die App aus und leitet `/api` an das Backend weiter, daher braucht das
Backend kein CORS.

| Variable | Bedeutung | Standard |
|---|---|---|
| `BACKEND_URL` | URL des Backends | `https://spring-boot-production-3256.up.railway.app` |
| `PORT` | Port von nginx | `8080` |
