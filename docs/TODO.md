# TODO

Offene Punkte zur Supabase-Anbindung, Anmeldung und Gestaltung. Erledigtes wird gestrichen, nicht aufgehoben.

## Anmeldung: Deep Link statt Weiterleitung auf localhost

Stand: Die Bestätigungsmail führt nach dem Klick auf die "Site URL" des Supabase-Projekts, die noch
`http://localhost:3000` ist. Die Bestätigung selbst klappt, die Weiterleitung danach zeigt eine Fehlerseite.

- [ ] **Übergang:** Site URL im Dashboard (Authentication → URL Configuration) auf eine statische Seite setzen
      ("E-Mail bestätigt, du kannst dich in der App anmelden"), bis der Deep Link steht.
- [ ] Deep-Link-Schema festlegen (z. B. `pisa://auth`) und in Supabase unter "Redirect URLs" eintragen.
- [ ] Beim Registrieren `redirect_to` mitsenden (Parameter am `auth/v1/signup`-Aufruf).
- [ ] Schema registrieren: Android (`intent-filter` in `MainActivity`), iOS (`CFBundleURLTypes`),
      Desktop (macOS `CFBundleURLTypes` im Package, unter Windows/Linux Protokoll-Handler), Web entfällt.
- [ ] Link in der App auswerten: Tokens aus dem Fragment (`#access_token=…&refresh_token=…`) lesen und die Session
      speichern (`SessionStore.save`), danach "E-Mail bestätigt" anzeigen. Fehlerfälle (abgelaufen, schon benutzt) behandeln.
- [ ] Wenn der Deep Link steht: dasselbe für Passwort zurücksetzen (`auth/v1/recover`) nutzen.
- [ ] Tests: Parser für die Link-Fragmente (gültig, abgelaufen, manipuliert) und ViewModel-Verhalten.

## Supabase-Konfiguration

- [ ] `supabase/config.toml` anpassen oder die Auth-Abschnitte entfernen. Dort stehen lokale Defaults
      (`site_url = "http://127.0.0.1:3000"`, `enable_confirmations = false`), die ein `supabase config push` auf das
      echte Projekt schreiben würde. Bis dahin **kein** `config push` ausführen.
- [ ] Auth-Einstellungen (Site URL, Redirect URLs, Passwort-Mindestlänge, E-Mail-Vorlagen) bewusst festlegen
      und dokumentieren.

## Synchronisierung

- [ ] Konto-Wechsel auf demselben Gerät: Lokale Antworten gehören dem nächsten Konto, das sich anmeldet.
      Entweder beim Abmelden löschen (nach einem letzten Push) oder pro Konto speichern.

## Sicherer Speicher

- [ ] Windows: Session mit DPAPI schützen. Linux: libsecret. Bisher liegt dort eine Datei, die nur der Besitzer lesen darf
      (nicht verschlüsselt).
- [ ] iOS: `KeychainSecretStore` auf dem Simulator oder Gerät prüfen (anmelden, App neu starten, noch angemeldet?).
      Bisher nur kompiliert.
- [ ] Web: Tokens liegen im `localStorage`. Auf Skripte von Drittanbietern achten.

## Passwortmanager

- [ ] iOS: Associated Domains (`webcredentials:`), sobald es eine eigene Domain gibt.
- [ ] Android: Digital Asset Links, damit Passwortmanager Zugangsdaten zwischen Web und App teilen.
- [ ] Desktop: kein natives Autofill. Auto-Type und Copy & Paste des Passwortmanagers funktionieren.

## Gestaltung: Light Theme optimieren

Stand: Die App läuft immer im Dark Theme (`PisaTheme(darkTheme = true)`), weil das milchige Glas einen dunklen
Hintergrund für genug Kontrast braucht. Das Light Theme (`PisaLightColorScheme`, `LightGlassColors`) ist vorhanden,
aber nicht abgestimmt.

- [ ] Glas im Light Theme lesbar machen: Tint, Ränder und Hintergrund (`LightGlassColors`) so wählen, dass Text auf
      den Karten und in der Navigationsleiste genug Kontrast hat (WCAG AA, mind. 4.5:1 für Fließtext).
- [ ] Farbflecken im `GlassBackground` für hellen Hintergrund anpassen (`BLOB_DARKENING` gilt bisher für beide Themes).
- [ ] Haze-Glas: Die helle Material-Antwort (`LightGlassResponse` in `GlassCard.kt`, `whitePoint` 0.55) hellt stark auf
      und muss evtl. abgeschwächt werden.
- [ ] Danach `PisaTheme` dem System folgen lassen (`darkTheme = isSystemInDarkTheme()`) und auf allen Plattformen
      in Hell und Dunkel prüfen.

## Aufräumen

- [ ] Auth-Use-Cases in eine Datei pro Klasse aufteilen (`AuthUseCases.kt`), wie im Rest des Projekts.
- [ ] Alle Unit-Tests laufen lassen, bevor committet wird: `./gradlew :composeApp:allTests :composeApp:testAndroidHostTest`.
      Die neuen Tests sind bisher nur kompiliert, nicht ausgeführt.
