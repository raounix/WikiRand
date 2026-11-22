# WikiRand

[![GitHub license](https://img.shields.io/github/license/captainpick/WikiRand?style=flat-square)](LICENSE)

A small desktop **widget** that shows the summary of a random Wikipedia article every few minutes, with a button to open the full article in your browser.

ویجت دسکتاپ که هر چند دقیقه (به انتخاب شما) یک مطلب تصادفی از ویکی‌پدیا پیدا می‌کند، خلاصه‌اش را نشان می‌دهد و لینک خواندن کامل مطلب را می‌دهد.

## Features

- Random article summary (title, short description, image, intro) from the official Wikipedia REST API
- Auto-refresh on an interval you choose (1 minute – 24 hours), with a progress bar and countdown
- Pauses while your mouse is over the widget, so the article doesn't change while you read
- Back/forward through recently shown articles; the next article is prefetched, so it appears instantly
- Any Wikipedia language (Persian by default), with RTL layout and a Persian UI for `fa`
- Frameless, always-on-top widget that remembers its position and size; light/dark/auto theme; adjustable opacity
- Tray menu (show/hide, next, pause, always on top, settings, quit) and optional launch at login

Keyboard: `Space` next · `←` `→` history · `Enter` open in browser · `P` pause · `Esc` hide

## Run

Requires Node.js 18+.

```bash
npm install
npm start
```

Add it to your app menu (Linux):

```bash
npm run install-desktop
```

Turn on **Launch at login** in the widget settings to start it automatically.

### Notes for Linux (GNOME/KDE on Wayland)

Wayland doesn't let apps keep themselves on top or choose their own position, so WikiRand runs through XWayland (`--ozone-platform=x11`). This is set up for you in `npm start`, the launcher, and the autostart entry.
The tray icon on GNOME needs the AppIndicator extension (enabled by default on Ubuntu).

## Project layout

```
src/main.js          window, tray, IPC, settings
src/wiki.js          Wikipedia API client
src/preload.js       safe bridge between the UI and the main process
src/renderer/        widget UI (HTML/CSS/JS)
scripts/             icon generator and Linux launcher installer
```

## License

Copyright (c) CaptainPick. Licensed under the [GPL v3.0](LICENSE) license.
