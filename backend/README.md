
## Firebase

Der Firebase-Service-Account liegt nicht im Repo. Das Backend liest ihn aus der Umgebungsvariable
`FIREBASE_SERVICE_ACCOUNT_JSON` (ersatzweise `FIREBASE_CONFIG_JSON`): kompletter Inhalt der
`serviceAccountKey.json`, als JSON oder Base64 (`base64 -w0 serviceAccountKey.json`).
Ohne Variable startet das Backend ohne Firebase.
