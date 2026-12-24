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
"In Prüfung". Moderatoren und Admins (`app_metadata.role` = `moderator` | `admin`, nur per Service Role setzbar:
Dashboard → Authentication → User → "Raw app meta data") prüfen sie in der App unter Mehr → "Antworten prüfen":
Freigeben, Ablehnen mit Begründung, Meldungen verwerfen. Nutzer melden fremde Antworten (max. 20 pro Tag); ab
3 Meldungen ist eine Antwort offline (`reported_hidden`), bis jemand entscheidet.

- [ ] Rollen-Speicher auf Tabelle `user_roles` + Custom Access Token Hook umstellen (Rollenänderung sofort wirksam,
      Verwaltung in der App). Bisher greift eine neue Rolle erst nach dem nächsten Token-Refresh. Policies bleiben,
      da sie nur `is_moderator()` / `is_admin()` nutzen.
- [ ] Admin-Rechte in der App: Fragenkatalog pflegen, Rollen vergeben, Anzeigenamen zurücksetzen.
- [ ] Tests für RLS, Spaltenrechte und Trigger gegen lokale Supabase (`supabase start`), v. a. Melden,
      `review_answer` und die Review-Regeln.
- [ ] Autoren sehen nicht, dass ihre Antwort wegen Meldungen offline ist (Badge zeigt weiter "Veröffentlicht").
      `reported_hidden` mitsynchronisieren und anzeigen.
- [ ] Automatische Vorprüfung gemeldeter oder eingereichter Antworten (z. B. Moderations-API per Edge Function).
- [ ] Autoren benachrichtigen, wenn eine Antwort freigegeben oder abgelehnt wurde (bisher sehen sie es erst nach dem
      nächsten Sync am Badge).

- [ ] **Antworten anderer liken** (kleines Herz, statt eines Up-/Down-Votings).
  - An jeder fremden veröffentlichten Antwort ein kleines Herz-Icon zum Liken/Entliken (nur angemeldet, nicht die
    eigene Antwort). Gelikte Antworten sind die Favoriten des Nutzers.
  - Im Bereich "Antworten anderer" ein Umschalter "Alle" / "Favoriten": icon-basiert (z. B. Liste / Herz),
    dezent neben der Überschrift, nicht dominant.
  - Backend: Tabelle `answer_likes` (author_id + question_number der Antwort, user_id, created_at), Primary Key auf
    (Antwort, user_id); RLS: nur eigene Likes schreiben/löschen. `published_answers()` liefert zusätzlich
    `liked_by_me` (und evtl. `like_count`).
  - App offline-first: Likes lokal speichern (PENDING) und synchronisieren, wie Antworten. Der Favoriten-Filter
    funktioniert offline auf dem Cache.
  - Offen: Like-Zahl öffentlich zeigen und danach sortieren? (Vorsicht vor Beliebtheitswettbewerb, siehe Diskussion
    zu Instagram; evtl. Zahl nur für den Autor.)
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
- [ ] Room-Migrationstests: `room-testing` (MigrationTestHelper) einbinden und die Auto-Migrationen prüfen,
      v. a. 8 → 9 (neuer Primärschlüssel für `answer`).
