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

## Datenschutz und Sicherheit

- ReelBlocker hat **keine Internet-Berechtigung**. Es kann nichts senden, auch wenn es wollte.
- Die Bedienungshilfe sieht **nur Instagram und TikTok**, keine anderen Apps.
- Gespeichert wird nur der Zählerstand für vorgeschlagene Instagram-Beiträge, und zwar nur auf deinem Handy.
- Installiere die APK **nur aus den [Releases dieses Repositorys](https://github.com/Blizzard1717/reelblocker/releases)**.
  Jede Version ist mit demselben Schlüssel signiert, Zertifikat SHA-256:
  `d7873af5fc5203f0781557b6b74763e62fa9761cb1bc96dc9b444549141bb29d`.
  Lässt sich ein Update nicht über die installierte Version installieren, stammt es nicht von hier.

**Diagnose:** Der Knopf „Diagnose aufzeichnen“ in der App ist für die Fehlersuche gedacht. Die Datei bleibt auf deinem
Handy, kann aber sichtbare Bildschirmtexte (z. B. Chat-Nachrichten) enthalten. Lade sie **niemals öffentlich** hoch,
z. B. nicht in ein GitHub-Issue.

Instagram und TikTok ändern ihre Oberfläche regelmäßig. Dann kann die Erkennung zeitweise ausfallen,
bis eine neue Version erscheint.

---

Für Entwicklung und Wartung (Erkennungsregeln, Releases, Signierschlüssel): siehe [ENTWICKLUNG.md](ENTWICKLUNG.md).
