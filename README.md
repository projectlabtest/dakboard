# Event Board

A self-contained digital-signage server written in a single Java file — event boards,
schedules, room displays, and slideshows for churches and organizations. Includes a web
admin, device-to-output routing, and multi-client boards (one account per organization).

## Features

- **TV outputs** — Board (clock, weather, Bible verse, event rundown, photo slideshow, ticker),
  Schedule (full rundown), Room display, and full-screen Slides
- **Web admin** — edit settings in one place; changes appear on all TVs automatically
- **Multi-client boards** — sign up at `/c`; each board gets its own URL (`/c/<name>`),
  login, settings, photos, and events
- **Device routing** — open `/event-board/device` on every TV, then assign its IP to an
  output in the admin DEVICES panel (TVs switch automatically)
- **Photos & branding** — per-board photo slideshow and logo
- **Events** — from ICS feeds (cached), plus weather, Bible verses, announcements, and a scrolling ticker
- **12 color themes** — Default, Dark, and 10 combined palettes (Ocean, Forest, Grape,
  Slate, Crimson, Teal, Cocoa, Sunset, Aurora, Seabreeze) applied to every output
- **Security** — session-cookie login with CSRF protection and changeable passwords

## Requirements

- JDK 11 or newer (developed and tested with Zulu JDK 17)
- No external libraries — the whole server is `EventBoard.java`

## Quick start

```bat
javac EventBoard.java
java EventBoard 8080
```

Or double-click `run-event-board.bat` (compiles and starts on port 8080).
On first run you choose the admin password; it is stored in `admin-credential.json`
(gitignored — never commit it). The username/password can also be supplied with the
`EVENT_BOARD_ADMIN_USERNAME` and `EVENT_BOARD_ADMIN_PASSWORD` environment variables.

| URL | What it is |
| --- | --- |
| `http://localhost:8080/event-board` | Main board output (TV) |
| `http://localhost:8080/event-board/login` | Admin sign-in (lands on the admin page) |
| `http://localhost:8080/event-board/admin` | Admin control page |
| `http://localhost:8080/event-board/editor` | Limited content editor |
| `http://localhost:8080/event-board/schedule` | Schedule output |
| `http://localhost:8080/event-board/room` | Room display output |
| `http://localhost:8080/event-board/slides` | Full-screen slideshow output |
| `http://localhost:8080/event-board/device` | TV launcher — redirects each device to its assigned output |
| `http://localhost:8080/c` | Client boards — list & sign-up |
| `http://localhost:8080/c/<name>` | Client board (also `/admin`, `/schedule`, `/room`, `/slides`, `/device`) |
| `http://localhost:8080/api/event-board/*` | JSON API (settings, events, photos, login, clients) |

Old `/dakboard...` and `/lhc-events-board...` URLs redirect to the new paths.

## Files

| File | Purpose |
| --- | --- |
| `EventBoard.java` | The entire server (HTTP, auth, storage) |
| `admin.html`, `editor.html`, `login.html`, `clients.html` | Admin / editor / login / client pages |
| `board.html`, `schedule.html`, `room.html`, `slides.html` | TV output pages |
| `settings.json` | Platform board settings (managed from the admin page) |
| `clients/<name>.json` | Per-client settings |
| `photos/` | Uploaded photos (`/photos/...`; clients use `/photos/<client>/...`) |
| `events.cache.json`, `sample-events.ics` | Cached and sample calendar events |
| `run-event-board.bat` | Windows launcher |

## Docker

Requires Docker with Compose.

```bash
cp .env.example .env        # then set DAKBOARD_ADMIN_PASSWORD (12+ characters)
docker compose up -d --build
```

- The display and admin pages are at `http://<host>:8080/event-board` (see the table above).
- Platform data (settings, credentials, client boards, photos/videos, calendar cache) is stored in
  the `event-board-data` named volume, mounted at `/data`. Recreating the container or upgrading the
  image keeps this data. First start copies the default settings only if `settings.json` is missing.
- The container runs as a non-root user (uid 10001).
- **Backups:** `docker run --rm -v event-board-data:/data -v "$PWD":/backup alpine tar czf /backup/event-board-data.tgz -C /data .`
- **Restore** (stop the container first with `docker compose stop`): `docker run --rm -v event-board-data:/data -v "$PWD":/backup alpine sh -c "cd /data && tar xzf /backup/event-board-data.tgz"`
- **Upgrades:** `git pull`, then `docker compose up -d --build`.
- **Logs:** `docker compose logs -f event-board`.
- Credentials and instance data are never copied into the image (see `.dockerignore`).

## Deploying

- **HTML/CSS/JS changes** are read on every request — replace the file, no restart needed.
- **Java changes** — recompile (`javac EventBoard.java`) and restart.
- Any machine on the LAN can open the TV URLs; the TVs only need the server address.

## Notes

- The platform sign-in (`/event-board/login`) manages the platform board. Client owners
  sign in on their own board's admin page and manage only their own content.
- Credential files, `clients/`, and uploads are local instance data and are gitignored.

## Upgrading from the DakBoard names

The project is now called **Event Board**. Existing installations keep working:

- `DakBoard.java` is now `EventBoard.java`. Run `javac EventBoard.java` and `java EventBoard 8080`.
- `run-dakboard.bat` still works and forwards to `run-event-board.bat`.
- Environment variables are now `EVENT_BOARD_*` (for example `EVENT_BOARD_ADMIN_PASSWORD`). The old `DAKBOARD_*` names are still read as a fallback, so nothing has to change at first.
- The sign-in session cookie was renamed, so everyone is signed out once after the upgrade.
- Old `/dakboard...` and `/lhc-events-board...` URLs redirect to the new paths.
