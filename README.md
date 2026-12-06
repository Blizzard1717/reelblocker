# ReelBlocker

ReelBlocker hält dich aus den Endlos-Video-Feeds von Instagram und TikTok heraus. Nachrichten, Freunde und Profile funktionieren weiter.

**Gesperrt** (die App springt sofort zurück in deine Nachrichten, ohne Meldung):

- Instagram: Reels-Tab, Entdecken/Suche-Raster, der Reels-Feed (auch wenn man aus einem Reel weiterwischt)
- TikTok: Startseite („Für dich“ und „Folge ich“), Entdecken- und Freunde-Feed

**Erlaubt:**

- Chats und Direktnachrichten, Profile, Stories, Kamera und Posten
- Der Instagram-Home-Feed mit Beiträgen von Accounts, denen du folgst – unbegrenzt.
  **Vorgeschlagene Beiträge** („Für dich vorgeschlagen“, mit „Folgen“-Knopf) sind begrenzt:
  4 Stück sind erlaubt, beim 5. springst du in die Nachrichten. Danach ist der vorgeschlagene Feed gesperrt,
  bis **10 Minuten lang** kein vorgeschlagener Beitrag mehr auf dem Bildschirm war; jeder Versuch in dieser Zeit
  schickt dich wieder in die Nachrichten und startet die 10 Minuten neu. Danach beginnt der Zähler wieder bei 0.
  Das bleibt auch gespeichert, wenn du Instagram, ReelBlocker oder das Handy neu startest.
- Die Suche nach Personen in Instagram (sobald du ins Suchfeld tippst)
- Genau **ein** Video, das du aus einem Chat heraus öffnest. Wischst du zum nächsten Video weiter, landest du wieder im Chat.

Es gibt **keinen Ausschalter**, keine Pause und keine Einstellungen. ReelBlocker ist an oder deinstalliert.
Die App hat keine Internet-Berechtigung, sammelt keine Daten und zeigt keine Werbung.

---

## 1. Installieren

1. Öffne auf dem Handy im Browser die Seite **Releases** dieses Repositorys
   (`https://github.com/Blizzard1717/reelblocker/releases`).
   Ein GitHub-Konto brauchst du dafür nicht.
2. Tippe beim neuesten Release auf die Datei **`ReelBlocker-….apk`**, um sie herunterzuladen.
3. Öffne die heruntergeladene Datei (Benachrichtigung oder App „Dateien“ → „Downloads“).
4. Android fragt, ob dein Browser bzw. „Dateien“ **unbekannte Apps installieren** darf.
   Tippe auf **Einstellungen**, schalte **„Dieser Quelle vertrauen“ / „Aus dieser Quelle zulassen“** ein und geh zurück.
5. Tippe auf **Installieren**. Falls Google Play Protect warnt („Unbekannte App“), tippe auf **Trotzdem installieren**
   (bei manchen Geräten erst auf „Weitere Details“).

**Updates:** Einfach die neue APK genauso herunterladen und installieren. Sie wird über die alte Version installiert,
die Einstellungen bleiben erhalten.

## 2. „Eingeschränkte Einstellungen“ zulassen (Android 13 und neuer)

Android sperrt bei Apps, die nicht aus dem Play Store kommen, zunächst die Bedienungshilfen. Das musst du einmalig freigeben:

1. Versuche zuerst einmal, die Bedienungshilfe einzuschalten (Schritt 3). Android zeigt dann „Eingeschränkte Einstellung“ – das ist normal.
2. Öffne **Einstellungen → Apps → ReelBlocker** (oder: App-Symbol lange drücken → „App-Info“ / ⓘ).
3. Tippe oben rechts auf das **Drei-Punkte-Menü ⋮** → **„Eingeschränkte Einstellungen zulassen“** und bestätige mit PIN/Fingerabdruck.
   (Der Menüpunkt erscheint erst, nachdem du Schritt 1 einmal versucht hast.)
4. Auf Android 15/16 heißt es teils **„Eingeschränkte Einstellungen erlauben“**; bei manchen Geräten steht es direkt auf der App-Info-Seite statt im Menü.

## 3. Bedienungshilfe einschalten

1. Öffne die App **ReelBlocker**.
2. Tippe auf **„Bedienungshilfen öffnen“**.
3. Suche **ReelBlocker** (bei Samsung unter „Installierte Apps“ bzw. „Installierte Dienste“, bei Xiaomi unter „Heruntergeladene Apps“).
4. Schalte es ein und bestätige.
5. Zurück in ReelBlocker steht oben: **✅ Aktiv**.

## 4. Akku-Optimierung ausschalten

Sonst beendet Android den Dienst irgendwann still im Hintergrund.

1. In ReelBlocker auf **„Akku-Optimierung ausschalten“** tippen und **Zulassen** wählen.
   Der Knopf zeigt danach „Akku-Optimierung ist aus ✓“.
2. Zusätzlich je nach Hersteller:
   - **Samsung:** Einstellungen → Apps → ReelBlocker → Akku → **„Nicht eingeschränkt“**.
     Außerdem unter Akku → Hintergrundnutzungslimits sicherstellen, dass ReelBlocker **nicht** bei „Apps im Standby“ steht.
   - **Xiaomi/Redmi/POCO:** App-Info → Akkusparmodus → **„Keine Einschränkungen“** und **Autostart** einschalten.
   - **Huawei/Honor:** Einstellungen → Akku → App-Start → ReelBlocker **manuell verwalten**, alle drei Schalter an.
   - **OnePlus/Oppo/Realme:** App-Info → Akku → **„Hintergrundaktivität zulassen“**.

Wenn ReelBlocker nach einem Neustart oder nach ein paar Tagen nicht mehr blockiert: App öffnen und schauen, ob oben „✅ Aktiv“ steht.
Falls nicht, Schritt 3 wiederholen.

---

## 5. Wenn nach einem Instagram-/TikTok-Update etwas nicht mehr stimmt

Instagram und TikTok ändern ihre Oberfläche regelmäßig. Dann wird vielleicht ein Feed nicht mehr gesperrt –
oder etwas Erlaubtes wird fälschlich gesperrt. So bekommst du es repariert:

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

---

## Für später: Technisches

### Wo die Erkennungsregeln stehen

Alles, was Instagram/TikTok-spezifisch ist (Paketnamen, View-IDs, Texte auf Deutsch und Englisch, Deep Links),
steht in **einer** Datei: [`app/src/main/java/de/reelblocker/Rules.kt`](app/src/main/java/de/reelblocker/Rules.kt).
Jede Regel kombiniert mehrere Signale (View-ID **und/oder** Beschriftung, ausgewählter Tab, An-/Abwesenheit anderer Elemente),
damit eine einzelne umbenannte ID nicht alles lahmlegt. Unit-Tests dazu liegen unter `app/src/test/`.
Wie viele vorgeschlagene Instagram-Beiträge erlaubt sind und wie lange die Sperre dauert, steht dort als
`IG_SUGGESTED_LIMIT` und `IG_SUGGESTED_QUIET_MS`.

Abgedeckte Pakete: Instagram `com.instagram.android`; TikTok `com.zhiliaoapp.musically` (die Version in Deutschland),
`com.ss.android.ugc.trill` und `com.zhiliad.trill`.

### Neue Version veröffentlichen

- Jeder Push auf `main` baut eine signierte APK (unter **Actions** → Lauf → „Artifacts“).
- Ein Tag `v…` (z. B. `v1.0.1`) baut zusätzlich ein **GitHub-Release** mit der APK:
  ```
  git tag v1.0.1
  git push origin v1.0.1
  ```

### Signierschlüssel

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
dann einmal ReelBlocker deinstallieren und neu installieren (und Schritte 2–4 wiederholen).
Bewahre deshalb die Sicherungskopie des Schlüssels samt Passwort gut auf (z. B. im Passwort-Manager).
