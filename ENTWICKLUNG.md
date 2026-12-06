# ReelBlocker – Entwicklung und Wartung

Notizen für die Pflege der App. Für die Installation und Nutzung siehe [README.md](README.md).

## Erkennung reparieren, wenn Instagram/TikTok etwas ändern

1. Öffne **ReelBlocker** und tippe auf **„Diagnose aufzeichnen“**.
2. Öffne **Instagram oder TikTok**. Die Aufzeichnung startet automatisch und läuft **30 Sekunden**
   (eine kurze Meldung zeigt Start und Ende). Das Blockieren bleibt dabei an.
3. Mach in diesen 30 Sekunden genau das, was falsch läuft (z. B. den Reels-Tab antippen, oder ein Video aus einem Chat öffnen und weiterwischen).
4. Zurück in ReelBlocker → **„Letzte Diagnose teilen“** → z. B. per Mail an dich selbst oder in Google Drive speichern.
5. Gib die Datei an Claude mit einem Satz dazu, was du gemacht hast und was falsch war, z. B.:
   > „Hier ist eine ReelBlocker-Diagnose. Ich habe in Instagram auf den Reels-Tab getippt und wurde nicht zurückgeschickt.
   > Bitte passe die Regeln in `app/src/main/java/de/reelblocker/Rules.kt` an und veröffentliche eine neue Version.“

**Datenschutz-Hinweis:** Die Datei enthält die Texte, die in den 30 Sekunden auf dem Bildschirm sichtbar waren
(jeweils auf 40 Zeichen gekürzt), also eventuell auch Namen und Chat-Nachrichten. Öffne möglichst einen unverfänglichen Chat
und schau vor dem Teilen kurz drüber. Die Datei bleibt auf deinem Handy, bis du sie selbst teilst; es werden höchstens die letzten 5 Aufzeichnungen behalten.

**Diagnose-Dateien niemals öffentlich hochladen** (z. B. nicht in ein GitHub-Issue dieses Repositorys oder
in einen Commit). Dieses Repository ist öffentlich – alles, was hier landet, kann jeder lesen.

## Wo die Erkennungsregeln stehen

Alles, was Instagram/TikTok-spezifisch ist (Paketnamen, View-IDs, Texte auf Deutsch und Englisch, Deep Links),
steht in **einer** Datei: [`app/src/main/java/de/reelblocker/Rules.kt`](app/src/main/java/de/reelblocker/Rules.kt).
Jede Regel kombiniert mehrere Signale (View-ID **und/oder** Beschriftung, ausgewählter Tab, An-/Abwesenheit anderer Elemente),
damit eine einzelne umbenannte ID nicht alles lahmlegt. Unit-Tests dazu liegen unter `app/src/test/`.
Wie viele vorgeschlagene Instagram-Beiträge erlaubt sind und wie lange die Sperre dauert, steht dort als
`IG_SUGGESTED_LIMIT` und `IG_SUGGESTED_QUIET_MS`.

Abgedeckte Pakete: Instagram `com.instagram.android`; TikTok `com.zhiliaoapp.musically` (die Version in Deutschland),
`com.ss.android.ugc.trill` und `com.zhiliad.trill`.

## Neue Version veröffentlichen

- Jeder Push auf `main` baut eine signierte APK (unter **Actions** → Lauf → „Artifacts“).
- Ein Tag `v…` (z. B. `v1.0.1`) baut zusätzlich ein **GitHub-Release** mit der APK:
  ```
  git tag v1.0.1
  git push origin v1.0.1
  ```

## Signierschlüssel

Damit Updates sich über die alte Version installieren lassen, wird jede APK mit demselben Schlüssel signiert.
Der Schlüssel liegt **nur** als GitHub Secret vor und wird nie ins Repository eingecheckt (`.gitignore` schützt zusätzlich davor).

Benötigte Secrets (Repository → Settings → Secrets and variables → Actions):

| Secret | Inhalt |
| --- | --- |
| `KEYSTORE_BASE64` | Die Keystore-Datei (PKCS12) als Base64-Text |
| `KEYSTORE_PASSWORD` | Passwort des Keystores (gilt auch für den Schlüssel) |
| `KEY_ALIAS` | Name des Schlüssels im Keystore (`reelblocker`) |

Falls du den Schlüssel einmal neu anlegen musst (z. B. in einem neuen Repository) – mit **Git Bash** unter Windows:

```bash
PASS=$(openssl rand -base64 24)
openssl req -x509 -newkey rsa:4096 -sha256 -days 10950 -nodes \
  -keyout key.pem -out cert.pem -subj "/CN=ReelBlocker"
openssl pkcs12 -export -inkey key.pem -in cert.pem -name reelblocker \
  -out reelblocker-release.p12 -passout pass:"$PASS"
gh secret set KEYSTORE_BASE64 < <(base64 -w0 reelblocker-release.p12)
gh secret set KEYSTORE_PASSWORD --body "$PASS"
gh secret set KEY_ALIAS --body "reelblocker"
rm key.pem cert.pem
```

Alternativ mit dem `keytool` aus Android Studio:
`keytool -genkeypair -v -storetype PKCS12 -keystore reelblocker-release.p12 -alias reelblocker -keyalg RSA -keysize 4096 -validity 10950`
und danach die drei Secrets wie oben im Browser eintragen (für `KEYSTORE_BASE64` den Inhalt von `base64 -w0 reelblocker-release.p12`).

**Wichtig:** Ein neuer Schlüssel bedeutet, dass die nächste APK sich **nicht** über die alte installieren lässt –
dann einmal ReelBlocker deinstallieren und neu installieren (und die Einrichtungsschritte 2–4 aus der README wiederholen).
Bewahre deshalb die Sicherungskopie des Schlüssels samt Passwort gut auf (z. B. im Passwort-Manager).
