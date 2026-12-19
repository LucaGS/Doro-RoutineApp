# Dorroo – Routinen-App für Menschen mit ADHS

Dorroo hilft dabei, Alltagsroutinen in kleine, zeitlich begrenzte Schritte zu zerlegen und sie
Schritt für Schritt durchzuziehen: mit Timer, Tönen, Erinnerungen, Verlauf, Serien und
selbst gewählten Belohnungen.

Dieses Repository ist ein **Mono-Repo** und enthält beide Teile des Projekts:

| Ordner      | Inhalt                                   | Technik                                   |
|-------------|------------------------------------------|-------------------------------------------|
| `backend/`  | REST-API, Benutzerkonten, Datenhaltung   | Java 21, Spring Boot 4.2, PostgreSQL, JWT |
| `frontend/` | Mobile App (Android, iOS) und Web-Version | React Native 0.81, Expo SDK 54, React 19  |
| `admin-dashboard/` | Admin-Dashboard (Benutzer, Statistiken, Monetarisierung) | Angular 22, nginx |

Die App hieß früher eigenständig `ADHD-Routine-App-Dorro-Frontend`. Ihre komplette Git-Historie
wurde in dieses Repo übernommen (siehe [Herkunft der Historie](#herkunft-der-historie)).

---

## Inhalt

1. [Architektur im Überblick](#architektur-im-überblick)
2. [Repo-Struktur](#repo-struktur)
3. [Backend](#backend)
   - [Technologie-Stack](#technologie-stack-backend)
   - [Paketstruktur](#paketstruktur)
   - [Datenmodell](#datenmodell)
   - [REST-API](#rest-api)
   - [Authentifizierung und Sicherheit](#authentifizierung-und-sicherheit)
   - [Push-Benachrichtigungen](#push-benachrichtigungen)
   - [Konfiguration und Umgebungsvariablen](#konfiguration-und-umgebungsvariablen)
   - [Lokal starten](#backend-lokal-starten)
   - [Tests](#tests)
4. [Frontend (App)](#frontend-app)
   - [Technologie-Stack](#technologie-stack-frontend)
   - [Ordnerstruktur](#ordnerstruktur-der-app)
   - [Navigation und Screens](#navigation-und-screens)
   - [Kommunikation mit dem Backend](#kommunikation-mit-dem-backend)
   - [Offline-Funktionen auf dem Gerät](#offline-funktionen-auf-dem-gerät)
   - [Gestaltung, Barrierefreiheit, Bildschirmgrößen](#gestaltung-barrierefreiheit-bildschirmgrößen)
   - [Native Konfiguration und Config-Plugins](#native-konfiguration-und-config-plugins)
   - [Lokal starten](#app-lokal-starten)
   - [Builds mit EAS](#builds-mit-eas)
5. [Deployment](#deployment)
6. [Entwicklungs-Workflow](#entwicklungs-workflow)
7. [Herkunft der Historie](#herkunft-der-historie)

---

## Architektur im Überblick

```
┌──────────────────────────────┐        HTTPS / JSON         ┌──────────────────────────────┐
│  Dorroo-App (frontend/)      │  ─────────────────────────▶ │  Spring-Boot-API (backend/)  │
│  React Native + Expo         │   Authorization: Bearer JWT │  Java 21, Spring Security    │
│                              │ ◀─────────────────────────  │                              │
│  • lokale Erinnerungen       │                             │  • JPA / Hibernate           │
│  • Timer, Töne, Sessions     │                             │  • JWT (jjwt)                │
│  • SecureStore für Token     │                             │  • Expo-Push-Client          │
└──────────────┬───────────────┘                             └──────────────┬───────────────┘
               │ Expo Push Token                                            │ JDBC
               ▼                                                            ▼
     ┌───────────────────┐   Expo Push API (exp.host)               ┌───────────────┐
     │ Expo Push Service │ ◀────────────────────────────────────── │  PostgreSQL   │
     │  → FCM / APNs     │                                          └───────────────┘
     └───────────────────┘
```

* Die App spricht ausschließlich über die REST-API mit dem Backend. Jede Anfrage außer
  Registrierung und Login trägt ein JWT im `Authorization`-Header.
* Das Backend ist zustandslos (keine Server-Sessions). Alle Daten liegen in PostgreSQL.
* Erinnerungen an Routinen plant die App **lokal** auf dem Gerät, damit sie auch ohne Netz und ohne
  laufenden Server pünktlich kommen. Server-Push (über den Expo-Push-Dienst) ist zusätzlich
  vorhanden.
* Backend und Datenbank laufen auf [Railway](https://railway.app). Die Android-App wird mit
  [EAS Build](https://docs.expo.dev/build/introduction/) gebaut.

## Repo-Struktur

```
.
├── README.md            ← diese Datei
├── .gitattributes       ← Zeilenenden (mvnw immer LF, *.cmd immer CRLF)
├── .gitignore           ← repo-weite Regeln
├── backend/             ← Spring-Boot-Projekt (Maven)
│   ├── Dockerfile
│   ├── docker-compose.yml
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd, .mvn/
│   └── src/
│       ├── main/java/com/dorroo/…
│       ├── main/resources/application.yml
│       └── test/java/com/dorroo/…
└── frontend/            ← Expo-Projekt
    ├── App.js, index.js
    ├── app.json, eas.json, package.json
    ├── assets/          ← Icons, Splash, Bilder, 14 Töne
    ├── auth/  components/  context/  lib/  utils/
    └── plugins/         ← eigene Expo-Config-Plugins
```

Backend und App sind unabhängig voneinander baubar. Jeder Ordner hat seine eigene `.gitignore` und
seine eigenen Abhängigkeiten. Befehle für einen Teil führt man **im jeweiligen Ordner** aus.

---

## Backend

### Technologie-Stack (Backend)

| Bereich           | Technik                                                                 |
|-------------------|-------------------------------------------------------------------------|
| Sprache / Laufzeit | Java 21 (Eclipse Temurin)                                              |
| Framework         | Spring Boot 4.2 (`spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-validation`) |
| Datenbank         | PostgreSQL 15 (Produktion), H2 im Speicher (Tests)                      |
| ORM               | Hibernate / Spring Data JPA, Schema per `ddl-auto: update`              |
| Authentifizierung | JWT mit [jjwt](https://github.com/jwtk/jjwt) 0.13, BCrypt-Passwörter    |
| Push              | Expo Push API (eigener HTTP-Client), Firebase Admin SDK 9.12 (optional) |
| Boilerplate       | Lombok                                                                  |
| Build             | Maven (Wrapper `mvnw` im Repo)                                          |
| Container         | Mehrstufiges `Dockerfile` (Maven-Build → JRE-Alpine, läuft ohne Root)   |

### Paketstruktur

Alles liegt unter `backend/src/main/java/com/dorroo/` und ist nach Fachbereich geschnitten
(Controller, Service, Repository, Entity und DTOs eines Bereichs liegen zusammen). Die Tests liegen
im selben Paket wie der Code, den sie prüfen.

| Paket            | Aufgabe |
|------------------|---------|
| `auth`           | Registrierung, Login, Token-Erneuerung, Logout, Schutz vor Brute-Force (`LoginAttemptService`) |
| `security`       | Spring-Security-Konfiguration, JWT-Filter und `JwtService`, BCrypt und Laden der Benutzer (`UserAuthenticationConfig`) |
| `common`         | Querschnitt: zentrales Fehler-Mapping (`ApiExceptionHandler`), `InvalidRequestException` |
| `user`           | Entity `User` (inkl. Plan/Premium-Logik), Hilfe `CurrentUser` für den angemeldeten Benutzer |
| `account`        | App-Endpunkte für Plan und Einstellungen (`/app-config`) und Gutschein einlösen |
| `routine`        | Routinen: anlegen, ändern, löschen, sortieren, Wochenplan und Erinnerungszeit |
| `activity`       | Schritte (Aktivitäten) einer Routine: Dauer, Symbol, Foto, Zwischen- und End-Ton, Reihenfolge |
| `history`        | Abgeschlossene Durchläufe (`RoutineRun`) für Verlauf, Serien und Sterne |
| `reward`         | Belohnungen und Einlösungen; Sterne-Kontostand |
| `device`         | Expo-Push-Tokens der Geräte eines Benutzers |
| `push`           | Versand über die Expo Push API, Test-Endpunkt, optionale Firebase-Initialisierung (`FirebaseConfig`) |
| `promo`          | Gutscheincodes und Einlösungen (Service und Admin-Endpunkte) |
| `setting`        | App-Einstellungen aus der Datenbank (Service und Admin-Endpunkte) |
| `admin.auth`     | Anmeldung am Admin-Dashboard (eigener Admin-Token) |
| `admin.user`     | Benutzerverwaltung und CSV-Export |
| `admin.stats`    | Kennzahlen, Zeitreihen, Retention, Nutzung |
| `admin.campaign` | Push-Kampagnen an Benutzergruppen |
| `admin.audit`    | Protokoll aller Admin-Aktionen |

Jeder Admin-Bereich hat einen eigenen Controller unter `/api/v1/admin/…`; alle brauchen den Admin-Token.

### Datenmodell

Hibernate legt die Tabellen beim Start an bzw. ergänzt neue Spalten (`ddl-auto: update`). Es gibt
keine Migrations-Tools; neue Felder müssen daher **nullable** oder mit Default sinnvoll sein, damit
bestehende Zeilen gültig bleiben.

```
_user ──< routine ──< activity
  │
  ├──< routine_run        (Verlauf, Kopie von Name/Farbe/Symbol der Routine)
  ├──< reward
  ├──< reward_redemption  (Kopie von Name/Symbol/Kosten zum Zeitpunkt der Einlösung)
  └──< device_token
```

| Tabelle             | Wichtige Felder |
|---------------------|-----------------|
| `_user`             | `email` (eindeutig, kleingeschrieben), `password` (BCrypt), `firstname`, `lastname`, `role`, `tokenVersion` |
| `routine`           | `name`, `description`, `color`, `icon`, `scheduleDays` (Bitmaske Mo=1 … So=64), `scheduleTime` (`HH:mm`), `reminderEnabled`, `position` |
| `activity`          | `name`, `description`, `duration` (Sekunden), `position`, `icon`, `imageName`, `cuePercent` (wann der Zwischenton kommt), `cueSound`, `endSound` |
| `routine_run`       | `routineId`, `startedAt`, `finishedAt`, `plannedSeconds`, `actualSeconds`, `stepsTotal`, `stepsDone`, `stepsSkipped`; Index auf `(user_id, finishedAt)` |
| `reward`            | `name`, `icon`, `cost` (Sterne) |
| `reward_redemption` | `rewardName`, `rewardIcon`, `cost`, `redeemedAt` |
| `device_token`      | `token` (Expo Push Token), `updatedAt` |

**Sterne:** Jeder erledigte Schritt eines Durchlaufs bringt einen Stern. Der Kontostand ist
`Summe(stepsDone aller Durchläufe) − Summe(cost aller Einlösungen)` und wird bei jeder Abfrage
berechnet, nicht gespeichert.

Serien, Erfolge und Statistiken berechnet die App selbst aus dem Verlauf
(`frontend/lib/achievements.js`); das Backend speichert nur die Durchläufe.

### REST-API

Basis-URL in Produktion: `https://spring-boot-production-3256.up.railway.app`.
Alle Pfade außer `register` und `authenticate` brauchen `Authorization: Bearer <token>`.
Ohne gültiges Token antwortet die API mit **401** (nicht 403), damit die App zur Anmeldung
zurückkehren kann. Jeder Benutzer sieht und ändert nur seine eigenen Daten.

| Methode | Pfad | Zweck |
|---------|------|-------|
| `POST`   | `/api/v1/auth/register`           | Konto anlegen → `{ token }` |
| `POST`   | `/api/v1/auth/authenticate`       | Anmelden → `{ token }` |
| `POST`   | `/api/v1/auth/refresh`            | Neues Token für angemeldeten Benutzer |
| `POST`   | `/api/v1/auth/logout`             | Alle Tokens des Benutzers entwerten, Push-Tokens löschen |
| `POST`   | `/api/v1/auth/DeviceToken`        | Expo-Push-Token registrieren (Body `text/plain`) |
| `POST`   | `/api/v1/Routine`                 | Routine anlegen |
| `GET`    | `/api/v1/Routine/all`             | Alle Routinen |
| `PUT`    | `/api/v1/Routine/Update`          | Routine ändern |
| `PUT`    | `/api/v1/Routine/Order`           | Reihenfolge der Routinen speichern |
| `DELETE` | `/api/v1/Routine/Delete`          | Routine löschen (samt Aktivitäten) |
| `POST`   | `/api/v1/Activity`                | Aktivität anlegen |
| `GET`    | `/api/v1/Activity/routine/{routineId}` | Aktivitäten einer Routine |
| `PUT`    | `/api/v1/Activity/Update`         | Aktivität ändern |
| `POST`   | `/api/v1/Activity/UpdateActivityOrder` | Reihenfolge der Aktivitäten speichern |
| `DELETE` | `/api/v1/Activity/Delete`         | Aktivität löschen |
| `POST`   | `/api/v1/RoutineRun`              | Abgeschlossenen Durchlauf speichern |
| `GET`    | `/api/v1/RoutineRun/all`          | Verlauf |
| `DELETE` | `/api/v1/RoutineRun/{id}`         | Durchlauf löschen |
| `GET`    | `/api/v1/Reward/all`              | Belohnungen |
| `POST`   | `/api/v1/Reward`                  | Belohnung anlegen |
| `PUT`    | `/api/v1/Reward/{id}`             | Belohnung ändern |
| `DELETE` | `/api/v1/Reward/{id}`             | Belohnung löschen |
| `POST`   | `/api/v1/Reward/{id}/redeem`      | Belohnung mit Sternen einlösen (409 bei zu wenig Sternen) |
| `GET`    | `/api/v1/Reward/summary`          | Sterne verdient / ausgegeben / Kontostand, letzte Einlösungen |
| `POST`   | `/api/v1/push/test`               | Test-Push an alle Geräte des Benutzers |

Fehler werden zentral in `common/ApiExceptionHandler` in passende Statuscodes übersetzt
(z. B. 400 bei ungültigen Eingaben, 401 bei falschen Anmeldedaten, 404 bei fremden oder fehlenden Objekten, 409 bei bereits
registrierter E-Mail, 429 bei zu vielen Login-Versuchen).

### Authentifizierung und Sicherheit

* **Passwörter** werden mit BCrypt gehasht. E-Mails werden vor dem Speichern und beim Login
  getrimmt und kleingeschrieben.
* **JWT:** signiert mit `JWT_SECRET_KEY` (HMAC), gültig **365 Tage** (`jwt.expiration-days`). Die App
  holt sich regelmäßig über `/auth/refresh` ein frisches Token, wer sie nutzt, bleibt also angemeldet.
* **Logout entwertet alle Tokens:** Jedes Token enthält die `tokenVersion` des Benutzers. Logout
  erhöht sie, ältere Tokens werden danach vom `JwtAuthenticationFilter` abgelehnt.
* **Brute-Force-Schutz:** Nach 5 Fehlversuchen innerhalb von 15 Minuten wird die E-Mail für
  15 Minuten gesperrt (im Speicher, `LoginAttemptService`). Unbekannte E-Mail und falsches
  Passwort geben dieselbe Antwort.
* **Zustandslos:** keine HTTP-Sessions, CSRF ist daher deaktiviert.
* **Geheimnisse** liegen nie im Repo: Datenbank-Zugang, JWT-Schlüssel und Firebase-Service-Account
  kommen aus Umgebungsvariablen. Der Container läuft als unprivilegierter Benutzer.

### Push-Benachrichtigungen

1. Die App holt beim Start einen Expo Push Token (`frontend/utils/pushToken.js`) und schickt ihn an
   `POST /api/v1/auth/DeviceToken`.
2. Das Backend speichert ihn je Benutzer (`device`), beim Logout werden die Tokens gelöscht.
3. `push/ExpoPushClient` sendet Nachrichten an `https://exp.host/--/api/v2/push/send`. Expo leitet
   sie an FCM (Android) bzw. APNs (iOS) weiter. Ungültige Tokens werden anhand der Antwort entfernt.
4. Ist bei Expo „Enhanced Push Security“ aktiv, braucht das Backend `EXPO_ACCESS_TOKEN`.

Das Firebase Admin SDK wird nur initialisiert, wenn `FIREBASE_SERVICE_ACCOUNT_JSON` (oder das ältere
`FIREBASE_CONFIG_JSON`) gesetzt ist, sonst startet das Backend ohne Firebase. Der Wert ist der
komplette Inhalt der `serviceAccountKey.json`, als JSON oder Base64 (`base64 -w0 serviceAccountKey.json`).

### Konfiguration und Umgebungsvariablen

Konfiguriert wird alles in `backend/src/main/resources/application.yml`, Werte kommen aus der Umgebung:

| Variable | Pflicht | Bedeutung |
|----------|:------:|-----------|
| `DATABASE_URL` | ja (Prod) | JDBC-URL, z. B. `jdbc:postgresql://host:5432/db`. Default: `jdbc:postgresql://postgres:5432/auth_db` |
| `DATABASE_USERNAME` bzw. `POSTGRES_USER` | | DB-Benutzer, Default `postgres` |
| `DATABASE_PASSWORD` bzw. `POSTGRES_PASSWORD` | ja | DB-Passwort |
| `JWT_SECRET_KEY` | ja | Schlüssel zum Signieren der Tokens (Base64, mind. 256 Bit) |
| `FIREBASE_SERVICE_ACCOUNT_JSON` | nein | Firebase-Service-Account (JSON oder Base64) |
| `EXPO_ACCESS_TOKEN` | nein | Nur bei „Enhanced Push Security“ in Expo |
| `PORT` | nein | HTTP-Port, Default 8080 (Railway setzt ihn selbst) |
| `ADMIN_PASSWORD` | nein | Passwort fürs Admin-Dashboard; ohne Wert ist der Admin-Login gesperrt |
| `ADMIN_EMAIL` | nein | E-Mail fürs Admin-Dashboard, Default `luca.stieme@outlook.de` |

Einen JWT-Schlüssel erzeugt man z. B. mit `openssl rand -base64 32`.

### Backend lokal starten

**Mit Docker Compose** (startet PostgreSQL und das Backend):

```bash
cd backend
export POSTGRES_PASSWORD=geheim
export JWT_SECRET_KEY=$(openssl rand -base64 32)
docker compose up --build
# API unter http://localhost:8080
```

**Ohne Docker**, gegen eine eigene PostgreSQL-Instanz:

```bash
cd backend
export DATABASE_URL=jdbc:postgresql://localhost:5432/auth_db
export DATABASE_PASSWORD=geheim
export JWT_SECRET_KEY=$(openssl rand -base64 32)
./mvnw spring-boot:run
```

Schneller Test:

```bash
curl -X POST localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"firstname":"Test","email":"test@example.com","password":"geheim123"}'
```

### Tests

```bash
cd backend
./mvnw test
```

Die Tests laufen gegen eine H2-Datenbank im Speicher und brauchen keine externen Dienste.
Abgedeckt sind u. a. Login und Registrierung über die HTTP-Schicht, Sperre nach Fehlversuchen,
JWT-Erzeugung und -Prüfung, Routinen-, Aktivitäts-, Verlaufs- und Belohnungs-Logik, Push-Client und
Firebase-Konfiguration (derzeit 68 Tests).

---

## Frontend (App)

### Technologie-Stack (Frontend)

| Bereich        | Technik |
|----------------|---------|
| Framework      | React Native 0.81 mit der **New Architecture**, React 19.1 |
| Plattform      | Expo SDK 54 mit Dev-Client (kein Expo Go, wegen nativer Module) |
| Navigation     | React Navigation 7 (Stack) |
| UI             | React Native Paper 5, eigene Komponenten in `components/ui.js`, Emoji-Symbole |
| Listen         | `react-native-draggable-flatlist` + Reanimated 4 / Gesture Handler zum Sortieren per Ziehen |
| Speicherung    | `expo-secure-store` (Token, verschlüsselt), AsyncStorage (Einstellungen, laufende Session) |
| Benachrichtigungen | `expo-notifications` (lokal geplant, eigene Töne), `@react-native-firebase/messaging` (FCM) |
| Audio          | `expo-audio` (Töne in der Session) |
| Medien         | `expo-image-picker`, `expo-file-system` (Fotos zu Aktivitäten) |
| Web            | `react-native-web`, `@expo/metro-runtime` |
| Build          | EAS Build, eigene Config-Plugins in `plugins/` |

### Ordnerstruktur der App

| Pfad | Inhalt |
|------|--------|
| `App.js` | Einstieg: Theme, Navigation, Login-Prüfung, Fortsetzen einer laufenden Session |
| `constants.js` | `BackendUrl` – Adresse des Backends |
| `auth/tokenStorage.js` | Token im SecureStore (Android Keystore / iOS Keychain), im Web AsyncStorage |
| `components/` | Screens (`*Screen.js`), Formulare und Editoren für Routinen und Aktivitäten, Auswahl-Dialoge (`pickers.js`, `SoundPicker.js`), gemeinsame UI-Bausteine (`ui.js`) |
| `context/ThemeContext.js` | Helles und dunkles Farbschema, eine Akzentfarbe (Teal), WCAG-Kontraste dokumentiert |
| `lib/api.js` | Einzige Stelle für Backend-Aufrufe (`apiFetch`, `ApiError`) |
| `lib/wakeFetch.js` | Wiederholt Anfragen, bis das schlafende Railway-Backend wach ist |
| `lib/activeSession.js` | Merkt sich die laufende Routine, damit sie nach App-Wechsel oder Neustart weiterläuft |
| `lib/notifications.js` | Lokale Erinnerungen, Knöpfe „Jetzt starten“ / „10 Min später“, „Zeit ist um“-Meldungen |
| `lib/schedule.js` | Wochentage als Bitmaske (identisch zum Backend) |
| `lib/sounds.js` | Die 14 mitgelieferten Töne und ihre Zuordnung |
| `lib/icons.js` | Emoji-Symbole mit deutscher Bezeichnung und Suchbegriffen (nur bis Unicode 13) |
| `lib/templates.js`, `lib/rewardIdeas.js` | Fertige Routinen-Vorlagen und Belohnungsideen |
| `lib/achievements.js` | Serien und Erfolge, aus dem Verlauf berechnet |
| `lib/routineSort.js` | Sortierung der Routinenliste |
| `lib/layout.js` | Maße für kleine Handys, Foldables und Tablets |
| `lib/appearance.js` | Farbpalette für Routinen |
| `utils/pushToken.js` | Expo Push Token holen und an das Backend melden |
| `utils/activityImage.js` | Fotos zu Aktivitäten im App-Speicher ablegen |
| `plugins/` | Expo-Config-Plugins (siehe unten) |
| `assets/` | App-Icon, Splash, Benachrichtigungs-Icon, Bilder, `sounds/*.wav` |

### Navigation und Screens

Ein einziger Stack-Navigator in `App.js`:

| Route | Screen | Zweck |
|-------|--------|-------|
| `Welcome` | `WelcomeScreen` | Startseite für nicht angemeldete Benutzer |
| `Login` / `Signup` | `LoginScreen` / `SignupScreen` | Anmelden, Konto erstellen |
| `Main` | `MainScreen` | „Meine Routinen“: Liste, Sortieren, Wochenplan, Anlegen |
| `Routine` | `RoutineScreen` | Eine Routine mit ihren Schritten bearbeiten |
| `StartedRoutineSession` | `StartedRoutineSession` | Laufende Routine: Timer je Schritt, Zwischen- und End-Ton, Überspringen, Abschluss |
| `Templates` | `TemplatesScreen` | Vorlagen übernehmen |
| `History` | `HistoryScreen` | Verlauf und Erfolge |
| `Rewards` | `RewardsScreen` | Belohnungen anlegen und mit Sternen einlösen |
| `Settings` | `SettingsScreen` | Darstellung, Töne, Benachrichtigungen, Abmelden |

### Kommunikation mit dem Backend

* Alle Aufrufe gehen über `lib/api.js`: Token aus dem SecureStore lesen, JSON senden, Antwort parsen,
  bei Fehlern `ApiError` mit Status werfen. Bei **401** schickt die App zurück zur Anmeldung.
* Das Backend auf Railway schläft nach einigen Minuten ohne Anfragen ein. Die erste Anfrage weckt
  Spring Boot und PostgreSQL auf, was 30–45 Sekunden dauert. `lib/wakeFetch.js` wiederholt die
  Anfrage in dieser Zeit, statt einen Fehler zu zeigen.
* Die Backend-Adresse steht in `constants.js`. Im Web ist sie leer: Aufrufe gehen relativ an `/api`
  auf demselben Server, der die Seite ausliefert, und Caddy leitet sie an das Backend weiter.

### Offline-Funktionen auf dem Gerät

* **Erinnerungen** werden mit `expo-notifications` lokal nach Wochenplan und Uhrzeit der Routine
  geplant. Sie funktionieren ohne Netz und ohne Server. Auf Android nutzt die App dafür
  `USE_EXACT_ALARM`, damit sie pünktlich kommen.
* **Laufende Session:** Startzeit und Fortschritt liegen in AsyncStorage. Nach App-Wechsel, Sperren
  oder Neustart läuft die Routine an derselben Stelle weiter, die verstrichene Zeit zählt mit.
  Das Ende eines Schritts wird zusätzlich als lokale Benachrichtigung geplant, damit die
  „Zeit ist um“-Meldung auch im Hintergrund pünktlich kommt.
* **Töne:** 14 WAV-Dateien in `assets/sounds/` sind sowohl in der App als auch als
  Benachrichtigungstöne eingebaut (`app.json` → `expo-notifications.sounds`). Dateinamen nur aus
  Kleinbuchstaben, Ziffern und Unterstrichen (Android-Vorgabe).

### Gestaltung, Barrierefreiheit, Bildschirmgrößen

* Ruhige Gestaltung mit einer einzigen Akzentfarbe für „das, was du jetzt tun kannst“, helles und
  dunkles Schema (`userInterfaceStyle: automatic`).
* Symbole haben deutsche Bezeichnungen, die auch vorgelesen werden (Screenreader).
* `lib/layout.js` begrenzt die Inhaltsbreite auf großen Bildschirmen; ab einer bestimmten kürzeren
  Seite gilt ein Gerät als Tablet/Foldable. Android 16 ignoriert dort die Hochformat-Sperre, die
  App ist daher auch im Querformat nutzbar.

### Native Konfiguration und Config-Plugins

Die Ordner `android/` und `ios/` werden **nicht** eingecheckt, sondern bei jedem Build mit
`expo prebuild` aus `app.json` erzeugt (Continuous Native Generation).

| Datei | Zweck |
|-------|-------|
| `app.json` | Name, Paket `com.lucags.Dorroo`, Icons, Berechtigungen (z. B. Mikrofon ausdrücklich blockiert), Töne, Plugins, EAS-Projekt-ID |
| `google-services.json` | Firebase-Client-Konfiguration für Android (FCM) |
| `plugins/withFirebaseNotificationColor.js` | Löst einen Manifest-Konflikt zwischen `expo-notifications` und `@react-native-firebase/messaging` (beide setzen die Benachrichtigungsfarbe) |
| `plugins/withReleaseSigning.js` | Release-Builds nie mit dem Debug-Keystore signieren. EAS nutzt seine eigenen Credentials; lokal wird nur signiert, wenn `DORROO_UPLOAD_STORE_FILE`, `DORROO_UPLOAD_STORE_PASSWORD`, `DORROO_UPLOAD_KEY_ALIAS` und `DORROO_UPLOAD_KEY_PASSWORD` gesetzt sind |

Keystores (`*.keystore`, `*.jks`) sind per `.gitignore` ausgeschlossen.

### App lokal starten

Voraussetzungen: Node.js 20+ (empfohlen 22), npm, für Android ein Emulator oder Gerät mit
installiertem Dev-Client-Build.

```bash
cd frontend
npm install
npx expo start            # Metro-Bundler, Dev-Client verbindet sich
npx expo run:android      # nativer Debug-Build direkt aufs Gerät
npx expo start --web      # Web-Version im Browser
```

Gegen ein lokales Backend testen: `BackendUrl` in `frontend/constants.js` auf die Adresse des
Rechners im LAN setzen (z. B. `http://192.168.0.10:8080`), nicht `localhost`, da das Handy sonst
sich selbst anspricht.

### Builds mit EAS

EAS-Befehle laufen im Ordner `frontend/`. Das EAS-Projekt (`owner: lucags`,
`projectId e44eda80-…`) ist in `app.json` hinterlegt; EAS erkennt das Mono-Repo und lädt das ganze
Repo hoch, baut aber nur `frontend/`.

```bash
cd frontend
npx eas-cli build -p android --profile internal     # APK zum direkten Installieren
npx eas-cli build -p android --profile production   # AAB für Google Play, Versionscode zählt automatisch hoch
npx eas-cli build -p android --profile development  # Dev-Client
```

| Profil | Ergebnis |
|--------|----------|
| `development` | Dev-Client, interne Verteilung |
| `preview` | interne Verteilung |
| `internal` | Android-APK |
| `production` | Store-Build, `autoIncrement` |

---

## Deployment

| Teil | Wo | Wie |
|------|----|-----|
| Backend | Railway, Projekt „Routine App Backend“, Service „Spring Boot“ | Baut bei jedem Push auf den Standard-Branch mit `backend/Dockerfile`. Domain `spring-boot-production-3256.up.railway.app` |
| Datenbank | Railway, Service „Postgres“ | Verwaltetes PostgreSQL, Zugang über die Variablen oben |
| Web-Version | Railway, Service „Web“ | `frontend/web/Dockerfile`: `expo export --platform web`, ausgeliefert von Caddy. Caddy leitet `/api` an das Backend weiter (`frontend/web/Caddyfile`), daher kein CORS nötig. Domain `web-production-8b1125c1.up.railway.app` |
| Android-App | EAS Build | APK/AAB, siehe oben |
| Admin-Dashboard | Railway, Service „Admin“ | Root Directory `/admin-dashboard`, Angular-Build mit nginx, leitet `/api` an `BACKEND_URL` weiter |

**Railway und das Mono-Repo:** Der Service „Spring Boot“ muss als *Root Directory* `/backend`
eingestellt haben, damit Railway `backend/Dockerfile` und `backend/pom.xml` findet. Für einen
Service der App wäre es `/frontend`. Mit *Watch Paths* (`/backend/**` bzw. `/frontend/**`) baut
Railway nur dann neu, wenn sich der jeweilige Teil geändert hat.

---

## Admin-Dashboard

Angular-App in `admin-dashboard/` (Anleitung dort). Sie nutzt nur die Endpunkte unter
`/api/v1/admin/**`. Einziger Zugang: `ADMIN_EMAIL` mit dem Passwort aus `ADMIN_PASSWORD`. Der
Admin ist kein App-Konto, sein Token gilt 12 Stunden und nicht für App-Endpunkte.

Seiten: Übersicht (DAU/WAU/MAU, Premium, MRR), Benutzer (Suche, Export, Premium vergeben,
Push, sperren, löschen), Monetarisierung (Umsatz-Rechner), Gutscheincodes, Push-Kampagnen,
Nutzung & Retention, Einstellungen (Preise, Free-Limits, Paywall-Schalter), Protokoll.

Für die App gibt es zusätzlich `GET /api/v1/app-config` (Plan des Benutzers und die
Einstellungen) und `POST /api/v1/promo/redeem` (Gutscheincode einlösen).

## Entwicklungs-Workflow

* Änderungen am Backend und an der App, die zusammengehören (z. B. ein neues Feld in der API und
  in der App), kommen jetzt in **einen** Pull Request.
* Neue Felder im Backend immer abwärtskompatibel anlegen (nullable, sinnvoller Default), weil
  ältere App-Versionen auf den Handys weiterlaufen und das Schema per `ddl-auto: update` wächst.
* Vor einem PR: `cd backend && ./mvnw test`.
* Commit-Nachrichten und Kommentare sind auf Deutsch.

## Herkunft der Historie

Das Repo ist aus zwei Repos entstanden:

* `LucaGS/SpringbootBackendforDorooRoutineAppwithJWT` (dieses Repo) – das Backend wurde mit
  einem einzigen Umbenennungs-Commit nach `backend/` verschoben.
* `LucaGS/ADHD-Routine-App-Dorro-Frontend` – nach `frontend/` verschoben und mit
  `git merge --allow-unrelated-histories` samt aller Commits übernommen.

Commit-Hashes beider Historien sind unverändert. Die Historie einer Datei über den Umzug hinweg zeigt
`git log --follow -- frontend/App.js`.

Kommen im alten App-Repo noch Commits dazu (z. B. bereits offene Pull Requests), lassen sie sich
nachziehen:

```bash
git fetch https://github.com/LucaGS/ADHD-Routine-App-Dorro-Frontend.git main
git merge -X subtree=frontend FETCH_HEAD
```
