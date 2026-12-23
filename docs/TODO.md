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

## Veröffentlichte Antworten

Stand: Nutzer reichen einzelne Antworten zur Veröffentlichung ein (Voreinstellung im Konto); sie sind dann
"In Prüfung". Admins entscheiden bisher per SQL bzw. Dashboard:
`update answers set status = 'published' where ...` oder
`update answers set status = 'rejected', rejection_reason = '...' where ...`.

- [ ] **Rollen (User, Moderator, Admin)** als eigenes Feature, zusammen mit Prüf-Oberfläche und Melden.
  - Stand: `app_metadata.role` = `moderator` | `admin` (nur per Service Role setzbar), geprüft über
    `is_moderator()` (auch Admins) und `is_admin()`; `is_reviewer()` = Moderatoren, Admins, Service Role.
    Rolle setzen: Dashboard → Authentication → User → "Raw app meta data" oder Admin-API.
  - Rollen-Speicher evtl. auf Tabelle `user_roles` + Custom Access Token Hook umstellen (Rollenänderung sofort
    wirksam, Verwaltung in der App möglich). Policies bleiben, da sie nur die Hilfsfunktionen nutzen.
  - Rechte: Moderator = Antworten prüfen, Meldungen bearbeiten, Antworten offline nehmen. Admin = zusätzlich
    Fragenkatalog pflegen, Rollen vergeben, Anzeigenamen zurücksetzen.
  - App: Rolle aus dem Token lesen, Prüf-Oberfläche nur für Moderatoren/Admins anzeigen.
  - Tests für RLS, Spaltenrechte und Trigger gegen lokale Supabase (`supabase start`).
- [ ] Prüf-Oberfläche für Moderatoren (Liste aller Antworten "In Prüfung", Freigeben/Ablehnen mit Begründung).
- [ ] Autoren benachrichtigen, wenn eine Antwort freigegeben oder abgelehnt wurde (bisher sehen sie es erst nach dem
      nächsten Sync am Badge).

- [ ] Voting als eigenes Feature: Vorschlag "hilfreich"-Upvotes (kein Downvote), Sortierung danach, Zahl evtl. nur
      für den Autor sichtbar. Eigene Tabelle `answer_votes` (eine Stimme pro Nutzer und Antwort).
- [ ] **Antworten melden** (unangemessener oder gefährlich falscher Inhalt). Vorschlag, ohne externen Dienst:
  - Tabelle `answer_reports` (author_id + question_number der Antwort, reporter_id, reason, comment, created_at),
    Unique-Key auf (Antwort, reporter_id): eine Meldung pro Person und Antwort. Gründe als feste Liste:
    `inappropriate`, `wrong_or_dangerous`, `spam`, `other` (+ optionaler Freitext, max. 500 Zeichen).
  - Nur angemeldete Nutzer, nicht die eigene Antwort; Rate-Limit (z. B. max. 20 Meldungen pro Tag) per Trigger.
  - Ab einer Schwelle (z. B. 3 Meldungen) geht die Antwort automatisch zurück auf `in_review` und ist offline, bis
    ein Admin entscheidet. Bei einer Pilz-App ist "lieber vorsichtig" richtig.
  - App: "Melden"-Menü an jeder fremden Antwort, Dialog mit Grund. Gemeldete Antwort lokal sofort ausblenden.
  - Admins sehen Meldungen in der Prüf-Oberfläche (siehe oben). Später optional automatische Vorprüfung
    (z. B. Moderations-API per Edge Function) vor dem manuellen Review.
- [ ] **Anzeigenamen eindeutig machen**: jeden Namen nur einmal (Groß-/Kleinschreibung und Leerzeichen am Rand egal).
  - Backend: Unique-Index auf `lower(btrim(display_name))`.
  - Offline-Speichern verträgt sich nicht mit Eindeutigkeit: Namen nur online setzen (Verfügbarkeit prüfen, dann
    speichern), Fehler "Name schon vergeben" im Konto anzeigen. Die Voreinstellung "veröffentlichen" bleibt
    offline-fähig.
  - Vorhandene Dubletten vor dem Index auflösen (z. B. Zahl anhängen).
- [ ] **Anzahl der Antworten in der Fragenliste** anzeigen (veröffentlichte Antworten pro Frage).
  - Backend: Funktion `published_answer_counts()` (question_number, count) oder Spalte, die per Trigger gepflegt wird.
  - App: Zähler mit dem Fragenkatalog synchronisieren und in Room cachen (offline-first), in der Liste als kleines
    Badge neben den Punkten.
- [ ] Mehr als 500 veröffentlichte Antworten pro Frage: `published_answers()` begrenzt auf 500, ggf. Paging.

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
