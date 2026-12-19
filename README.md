
## Firebase

Der Firebase-Service-Account liegt nicht im Repo. Das Backend liest ihn aus der Umgebungsvariable
`FIREBASE_SERVICE_ACCOUNT_JSON` (ersatzweise `FIREBASE_CONFIG_JSON`): kompletter Inhalt der
`serviceAccountKey.json`, als JSON oder Base64 (`base64 -w0 serviceAccountKey.json`).
Ohne Variable startet das Backend ohne Firebase.

## Admin-Dashboard

Das Angular-Dashboard liegt in `admin-dashboard/` (eigene Anleitung dort) und nutzt die
Endpunkte unter `/api/v1/admin/**`. Einziger Zugang: `ADMIN_EMAIL` (Standard
`luca.stieme@outlook.de`) mit dem Passwort aus `ADMIN_PASSWORD`. Ist `ADMIN_PASSWORD` nicht
gesetzt, ist die Admin-Anmeldung gesperrt. Admin-Tokens gelten nicht für App-Endpunkte.

Für die App gibt es zusätzlich `GET /api/v1/app-config` (Plan des Benutzers und die
Einstellungen aus dem Dashboard) und `POST /api/v1/promo/redeem` (Gutscheincode einlösen).
