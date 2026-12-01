# WikiRand

[![GitHub license](https://img.shields.io/github/license/captainpick/WikiRand?style=flat-square)](LICENSE)

A small desktop **widget** that shows the summary of a random Wikipedia article every few minutes, with a button to open the full article in your browser.

ویجت دسکتاپ که هر چند دقیقه (به انتخاب شما) یک مطلب تصادفی از ویکی‌پدیا پیدا می‌کند، خلاصه‌اش را نشان می‌دهد و لینک خواندن کامل مطلب را می‌دهد.

## Features

- Random article summary (title, short description, image, intro) from the official Wikipedia REST API
- **Topics**: limit articles to subjects you care about (e.g. *programming*, *astronomy*, *تاریخ ایران*). Each topic is resolved to Wikipedia's own term, searched, and filtered by title/categories so you get on-topic articles, not ones that merely mention the word. With several topics, one is picked at random each time
- Auto-refresh on an interval you choose (1 minute – 24 hours), with a progress bar and countdown
- Pauses while your mouse is over the widget, so the article doesn't change while you read
- Back/forward through recently shown articles; the next article is prefetched, so it appears instantly
- Any Wikipedia language (Persian by default), with RTL layout and a Persian UI for `fa`
- Frameless, always-on-top widget that remembers its position and size; light/dark/auto theme; adjustable opacity
- Tray menu (show/hide, next, pause, always on top, settings, quit) and optional launch at login

Keyboard: `Space` next · `←` `→` history · `Enter` open in browser · `P` pause · `Esc` hide

## Install

You need **Git** and **Node.js 18 or newer** (check with `node -v`). WikiRand runs from the project folder; it doesn't need to be packaged.

### Linux

1. Install Git and Node.js. On Ubuntu 24.04+ / Debian 12+:

   ```bash
   sudo apt install git nodejs npm
   ```

   On older distros the packaged Node.js is too old; install the LTS version from [nodejs.org](https://nodejs.org/) or with [nvm](https://github.com/nvm-sh/nvm) instead.

2. Download WikiRand and its dependencies:

   ```bash
   git clone https://github.com/captainpick/WikiRand.git
   ```

   ```bash
   cd WikiRand
   ```

   ```bash
   npm install
   ```

3. **Ubuntu 23.10 and newer only:** let Electron use its sandbox (otherwise it exits with *"The SUID sandbox helper binary was found, but is not configured correctly"*):

   ```bash
   sudo ./scripts/setup-sandbox.sh
   ```

   This installs a small AppArmor profile for this project's Electron binary, the same approach Ubuntu uses for VS Code and Chrome. Run it again if you move the folder; remove it with `sudo ./scripts/setup-sandbox.sh --remove`.

4. Add WikiRand to your app menu, then start it from there (or run `npm start`):

   ```bash
   npm run install-desktop
   ```

5. To start it automatically, open the widget's settings (gear icon) and turn on **Launch at login**.

Notes:
- On Wayland (GNOME/KDE), apps can't keep themselves on top or choose their own position, so WikiRand runs through XWayland (`--ozone-platform=x11`). `npm start`, the app-menu launcher and the autostart entry already do this.
- The tray icon on GNOME needs the AppIndicator extension (enabled by default on Ubuntu).

### Windows 10/11

1. Install Git and Node.js. In PowerShell:

   ```powershell
   winget install Git.Git
   ```

   ```powershell
   winget install OpenJS.NodeJS.LTS
   ```

   Close and reopen PowerShell afterwards so `git` and `npm` are on your PATH. (Or download the installers from [git-scm.com](https://git-scm.com/) and [nodejs.org](https://nodejs.org/).)

2. Download WikiRand and its dependencies:

   ```powershell
   git clone https://github.com/captainpick/WikiRand.git
   ```

   ```powershell
   cd WikiRand
   ```

   ```powershell
   npm install
   ```

3. Add a WikiRand shortcut to the Start menu, then start it from there (or run `npm start`):

   ```powershell
   npm run install-desktop
   ```

4. To start it automatically, open the widget's settings (gear icon) and turn on **Launch at login**.

If PowerShell refuses to run `npm` with *"running scripts is disabled on this system"*, run `npm.cmd` instead of `npm`, or allow local scripts once with `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`.

### Update

From the `WikiRand` folder:

```bash
git pull
```

```bash
npm install
```

### Uninstall

1. Turn off **Launch at login** in the widget settings, then quit from the tray menu.
2. Remove the app-menu / Start-menu entry:

   ```bash
   npm run uninstall-desktop
   ```

3. Linux only, if you ran the sandbox setup:

   ```bash
   sudo ./scripts/setup-sandbox.sh --remove
   ```

4. Delete the `WikiRand` folder.

## Android app

`android/` is a standalone Android app (Kotlin + Jetpack Compose) with a
**Fluent 2** design: Fluent's neutral colour ramp, type ramp, corner radii,
shadows and motion, with WikiRand's indigo as the brand colour, in light and
dark. It is a port of the same core (`src/wiki.js` → `Wiki.kt`): random
articles, topics with redirect resolution and category matching, prefetching
and history.

- the reader: image, topic tag, title, description and intro; swipe for the
  next or previous article; auto-refresh on a timer with a progress bar and a
  pause button; *Read on Wikipedia*, share, and save for later
- **Saved** articles
- a **home-screen widget** that shows a random article and refreshes in the
  background (every 15 minutes to 12 hours); tap it to read the article, or
  the shuffle button for a new one
- settings: Wikipedia language, topics, interval, images, theme; the interface
  is Persian and right-to-left when the language is Persian

Build and install (needs JDK 17+ and the Android SDK; `android/local.properties`
points Gradle at it):

```bash
cd android
./gradlew :app:testDebugUnitTest      # JVM tests for the Wikipedia core and settings
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

As in Posdater, `settings.gradle.kts` pulls Google's Android artifacts from the
Myket mirror (`maven.myket.ir`), since Google's own Maven host refuses some
networks.

## Project layout

```
src/main.js          window, tray, IPC, settings
src/wiki.js          Wikipedia API client
src/preload.js       safe bridge between the UI and the main process
src/renderer/        widget UI (HTML/CSS/JS)
scripts/             icon generator, launcher installer, Ubuntu sandbox setup
```

## License

Copyright (c) CaptainPick. Licensed under the [GPL v3.0](LICENSE) license.
