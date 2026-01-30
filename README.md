# Push Notification Setup (Expo)

- Device-Token speichern: `POST /api/v1/auth/DeviceToken` mit Body `ExpoPushToken[xxxx]` (Content-Type `text/plain`, Authorization Bearer <user-jwt>). Token wird upsertet (`enabled=true`, `lastSeen=now`).
- Test-Push (nur ADMIN): `curl -X POST http://localhost:8080/push/test -H "Authorization: Bearer <admin-jwt>" -H "Content-Type: application/json" -d '{ "userId":1, "title":"Hello", "body":"World", "data":{"foo":"bar"} }'`
- Expo-Payload nutzt `channelId: "routine-timer"` und `sound: "default"`. Keine zusätzlichen ENV-Variablen für Expo nötig.
- Expo-Push-Token stammt aus der App (Expo Notifications SDK) und beginnt mit `ExpoPushToken[`.
