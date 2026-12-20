# Lupus Cams – Projektstand (Version 2.6, Stand 20.12.2026)

Neu in 2.6: Pro Kamera lässt sich der VLC-Abspieler (libVLC 3.6.0, `VlcPlayer.kt`) statt des Standard-Abspielers (Media3/ExoPlayer, `CameraPlayer.kt`, dort jetzt `ExoCameraPlayer`) wählen. Grund: Die Tapo C200 lief in VLC (PC und Handy) ruhig, im ExoPlayer blieb das Bild 4–8 Sekunden stehen (TCP) bzw. sprang (UDP). Das Projekt wird jetzt direkt im GitHub-Repository gepflegt (Claude hat Zugriff auf svenaltmann-ux/lupuscams, das Repository ist öffentlich).

Neu in 2.5 (enthält 2.4): Absturzbericht (`CrashLog.kt`, wird nach einem Absturz beim nächsten Start angezeigt), Schalter „RTP über UDP statt TCP" pro Kamera (gedacht für die Tapo C200, deren Bild 4–8 Sekunden stehen blieb; Ton lief weiter). Tapo C200: Port 554, Pfad `/stream1|/stream2`, Benutzer und Passwort = Kamerakonto aus der Tapo-App. Hintergrund: Version 2.3 stürzte auf dem Samsung A57 öfter ab, Ursache unbekannt.

Neu in 2.4: Bei Decoder-Fehlern (z. B. "Decoder failed: c2.exynos.hevc.decoder" auf dem Samsung A57 bei H.265-Streams der LE232/LE221) startet der Player einmal automatisch mit einem Software-Decoder neu (`CameraPlayer.kt`). Besser bleibt trotzdem H.264B in der Kamera.

Diese Datei ist für einen neuen Chat gedacht: ZIP anhängen, dann kann an der App weitergearbeitet werden.

## Ziel
Eigene Android-App, mit der Sven von unterwegs (über WireGuard-VPN der Fritzbox 7490, FRITZ!OS 7.62) sicher auf seine Kameras zu Hause zugreift. Android Studio ist ihm zu umständlich, die APK wird deshalb von GitHub Actions gebaut.

## Kameras
- Lupus LE202, LE204, LE221, LE232 (2 Stück): RTSP-Port 554, Pfad `/cam/realmonitor?channel=1&subtype=%d` (0 = Hauptstream, 1 = Substream). Die LE221 lief teils nur mit dem Zusatz `&unicast=true&proto=Onvif`.
- Hauptstream von LE232/LE221 zeigte kein Bild, solange die Kamera mit H.265 bzw. normalem H.264 kodierte. Mit **H.264B** in der Kamera funktioniert er (Ursache nicht abschließend geklärt, vermutlich Videoformat).
- Lupus LE200 = Foscam FI9821W/P: RTSP-Port 88, Pfade `/videoMain` und `/videoSub`, Weboberfläche Port 80, Schwenken über Foscam-CGI (`CGIProxy.fcgi?cmd=ptzMoveUp ...`). In der App gibt es dafür die Vorlage „Foscam / LE200".
- Imou Rex 3D: gleicher Pfad wie Lupus (Dahua-Stil), nicht getestet. In der Imou-Life-App muss RTSP/ONVIF ggf. aktiviert sein.

## Funktionen der App (Version 2.3)
- Kameras hinzufügen, bearbeiten, löschen; Kameras pro Seite wählbar (1, 2, 4, 6, 9), Blättern per Wischen oder Tasten
- Vollbild mit Ton (ein/aus), Wechsel Haupt-/Substream (bei Fehler automatisch Substream), „Neu laden"
- Schwenken/Neigen per ONVIF oder Foscam-CGI (Pfeiltasten, solange gedrückt)
- Digitaler Zoom per Zwei-Finger-Geste, Verschieben, Doppeltipp = zurücksetzen
- Netzwerksuche: prüft den Adressbereich auf offenen Port 554
- Entsperren per Biometrie/Displaysperre, Zugangsdaten verschlüsselt (EncryptedSharedPreferences), keine Screenshots
- Die Versionsnummer steht oben in der Titelleiste („Kameras v2.3")

## Aufbau des Projekts
- `app/src/main/java/de/example/lupuscams/`: `MainActivity.kt` (Sperre), `Screens.kt` (alle Oberflächen), `Camera.kt`, `CameraStore.kt`, `CameraPlayer.kt` (Media3/ExoPlayer, RTSP über TCP), `OnvifPtz.kt`, `FoscamPtz.kt`, `NetworkScanner.kt`
- `app/src/main/res/layout/player_view_texture.xml`: Videoansicht als TextureView (nötig für den Zoom)
- `app/lupuscams.keystore`: feste Signatur (Passwort `lupuscams`, Alias `lupuscams`), damit Updates über die installierte App gehen. Nicht ändern oder löschen.
- Root: `build.gradle.kts` (nur die zwei Plugin-Zeilen mit Version), `settings.gradle.kts`, `gradle.properties`, `gradle/wrapper`

## GitHub (Repository svenaltmann-ux/lupuscams, privat)
- Das Projekt liegt im Repository im Unterordner `LupusCams/LupusCams/`.
- Der Build-Ablauf liegt im Repository unter `.github/workflows/main.yml` (oberste Ebene) und baut mit `working-directory: LupusCams/LupusCams`. Die Datei `.github/workflows/build.yml` in dieser ZIP ist nur die Vorlage für ein Repository, in dem das Projekt auf oberster Ebene liegt.
- Update einspielen: bei GitHub angemeldet sein, `github.com/svenaltmann-ux/lupuscams/upload/main/LupusCams/LupusCams` öffnen, den **Ordner `app`** (nicht seinen Inhalt) hineinziehen, prüfen dass die Namen mit `app/` beginnen, Commit. Danach unter Actions warten (3–5 Minuten), bei grünem Haken `LupusCams-APK` herunterladen, darin liegt `app-debug.apk`.
- Fehlersuche: Actions > Lauf > build > roter Schritt > Suche `e: ` bzw. `What went wrong`.
- Die oberste `build.gradle.kts` nie löschen und nie mit der aus `app` überschreiben.
- Claude kann nicht selbst auf GitHub zugreifen (GitHub-Konto ist in Claude nicht verknüpft) und kann keine APK bauen (kein Android SDK, kein Zugriff auf die Google-Server). Der Code wurde nie von Claude kompiliert, Fehler kommen erst beim GitHub-Build.

## Mögliche nächste Schritte
- Aufnahmen abrufen, Bewegungsbenachrichtigung, weitere Imou-Funktionen
- Imou Rex 3D testen (Passwort = Gerätepasswort aus der Imou-Life-App)
- Kamera-Einstellungen exportieren/importieren, damit ein zweites Handy nicht alles neu eintragen muss
