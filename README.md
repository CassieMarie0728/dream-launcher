<div align="center">

# Blackout Home

**A dark, tactile Android launcher engineered for 1,000+ apps — built with instant drawer eviction, strict grid math, built-in Code & Prompt Vaults, Chaos AI, private GitHub backups, and a live Streamable HTTP MCP client.**

![Platform](https://img.shields.io/badge/Android-API%2024%E2%80%9336-0B0F0F?style=for-the-badge&logo=android&logoColor=981518)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-0B0F0F?style=for-the-badge&logo=kotlin&logoColor=F5F5F5)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0B0F0F?style=for-the-badge&logo=jetpackcompose&logoColor=981518)
![Room](https://img.shields.io/badge/Room-v8-0B0F0F?style=for-the-badge&logo=sqlite&logoColor=A8A9AD)
![MCP](https://img.shields.io/badge/MCP-Streamable%20HTTP-0B0F0F?style=for-the-badge&logoColor=981518)

*Zero corporate sheen. Zero lost snippets. Maximum control.*

</div>

---

## Table of Contents

- [Why Blackout Home?](#-why-blackout-home)
- [Core Launcher Experience](#-core-launcher-experience)
- [Built-In Vaults & Home Shelf](#-built-in-vaults--home-shelf)
- [Private GitHub Backup](#-private-github-backup)
- [Chaos AI Engine (Dual-Core)](#-chaos-ai-engine-dual-core)
- [MCP Servers (Streamable HTTP)](#-mcp-servers-streamable-http)
- [Dashboard Cards & Clocks](#-dashboard-cards--clocks)
- [Themes, Typography & Tactile Feel](#-themes-typography--tactile-feel)
- [Chaos Labs & Power Tools](#-chaos-labs--power-tools)
- [Architecture & Tech Stack](#-architecture--tech-stack)
- [Environment & Build Setup](#-environment--build-setup)
- [Permissions & Privacy](#-permissions--privacy)
- [Running Tests](#-running-tests)

---

## Why Blackout Home?

Most Android launchers fall apart the moment you cross a couple hundred apps—and they definitely weren't built for developers, tinkerers, or digital packrats who juggle snippets, AI prompts, links, and tools all day.

**Blackout Home** treats your phone like a fast, dark command deck:

- **Built for massive app libraries** with an unsorted inbox mindset, instant drawer eviction, and rapid sorting workflows.
- **Strict grid math** with custom folders, nested folder members, icon packs, shape masks, and full undo history.
- **Developer & creator vaults built right into your home pages**—plus a share-sheet-ready Home Shelf—all backed up to your own **private GitHub repositories**.
- **AI that actually helps you stay organized**, powered by a dual-core Gemini + OpenRouter free-model failover engine.
- **Real MCP connectivity** right inside Settings so you can talk to remote Streamable HTTP MCP servers straight from your pocket.

---

## Core Launcher Experience

### Strict Grid Home Pages & Dock
- Multi-page home layout with **per-page mood styling** (accent hex, dimming, mood title, label vibe, icon vibe, widget stacks, and indicator style).
- **Page indicator styles:** `Dots`, `Named Pill`, and interactive `Scrub Bar`.
- **Page transitions:** `Slide`, `Depth Fade`, `Cube Tilt`, and `Stack Zoom`.
- Customizable **Dock Bar**, **Page Manager**, **Workspace Profiles & Snapshots**, **Layout Lock**, and **Full Backup/Restore** (`BackupManager` + `UndoHistoryManager`).
- **PWA / Chrome Shortcut Pinning** (`PinShortcutActivity`) and custom **Web Link** creation (`WebLinkCreatorDialog`).
- **Edge Panels overlay** for fast side-access actions.
- **Android Home Widgets** via `BlackoutWidgetHost` with interactive resize dialogs and **Widget Stacks**.

### App Drawer & Eviction Flow
- Fast drawer built to handle **1,000+ installed packages** via `QUERY_ALL_PACKAGES` and live package sync (`PackageSyncObserver`).
- Sort modes: **A–Z**, **Most Used**, and **Recent**.
- **SpeedSort Blitz** for clearing out unsorted app backlogs fast.
- **Command HUD** search (`CommandSearchHelper`) with instant actions and AI command interpretation.
- **App Inspector** with custom swipe-up actions per app, custom icon overrides, and launch counters.
- **Custom Folders** with cover symbols, pack icon covers, corner radius customization, opening styles, manual/alpha sorting, and nested sub-folders (`folder_members`).

### Gesture Controls
Assign any of these actions to launcher gestures:
- Open App Drawer / Drawer Search / Home Shelf / Quick Menu / Page Manager / Settings / Hidden Vault
- Toggle Layout Lock / Toggle Flashlight / Expand Notification Shade / Launch Assigned App

---

## Built-In Vaults & Home Shelf

Blackout Home ships with **three permanent, first-class workspace vaults** plus a **PIN-locked Hidden Vault**:

### Code Vault (`CodeVaultHomePage`)
- Permanent home page for code snippets, scripts, and configs with **syntax highlighting** across **15 languages**:
  `Kotlin` · `JavaScript` · `TypeScript` · `Python` · `Bash / Shell` · `PowerShell (.ps1)` · `JSON` · `SQL` · `HTML / XML` · `CSS` · `Rust` · `Go` · `YAML` · `Markdown` · `Plain Text`
- **Auto-detect language + same-language Clean & Format** (so a PowerShell script stays PowerShell instead of getting translated into something else).
- **Per-field AI sparkle (`✨`) generators** on **Title**, **Description**, **Tags**, and **Folder**.
- One-tap **Explain** and code transformations powered by Chaos AI.

### Prompt Vault (`PromptVaultHomePage`)
- Dedicated home page for reusable AI prompts with `{{variable}}` token support (`PromptVariableHelper`).
- Attach visual reference images (`PromptImageStorage`) right on your prompt cards.
- **AI Identity suggestions** (title, short description, metadata) and **Prompt Body optimization**.

### Home Shelf (`HomeShelfSheet`)
- Drop notes, links, articles, and scratch thoughts onto your Shelf from anywhere on Android using the **Share Sheet** (`ShareToShelfActivity` → **"Save to Blackout Shelf"**).
- Pin, archive, edit, search, and run **AI Shelf Digests** (`AiShelfDigestCard`).
- Built-in **RSS / Atom Reader Panel** (`RssReaderPanel`) for custom news and threat-intel feeds.

### Hidden Vault (`HiddenVaultScreen`)
- Keep private/sensitive apps tucked away behind a **salted SHA-256 PIN lock** (`VaultSecurity`) with constant-time hash verification.

---

## Private GitHub Backup

Never lose a snippet, prompt, or saved link again. Each vault syncs independently to its own **private GitHub repository** via `GitHubVaultSync`—with one-click repo verification, private repo creation, push, pull, delete propagation, and auto-sync:

| Vault | Default Repo Name | Index File | Auto-Syncs |
| :--- | :--- | :--- | :--- |
| **Code Vault** | `blackout-code-vault` | `snippets-index.json` | Adds, edits, deletes |
| **Prompt Vault** | `blackout-prompt-vault` | `prompts-index.json` | Adds, edits, deletes |
| **Home Shelf** | `blackout-shelf-vault` | `shelf-index.json` | Adds, edits, pins, archives, deletes, and Android Share captures |

Each repository configuration (`owner`, `repo`, `branch`, `autoSync`, optional `tokenOverride`) is isolated per vault so you can mix repos or pause syncing individually.

---

## Chaos AI Engine (Dual-Core)

Built to stay responsive even when a provider hits rate limits or a build isn't wired to Firebase:

- **Primary Core:** Firebase AI Logic (Gemini) via `firebase-ai` + App Check.
- **Automatic Fallback Core:** OpenRouter free-tier auto-router (`openrouter/free`) with:
  - Automatic migration of retired free model slugs
  - Cached live `/api/v1/models` free-model discovery
  - Multi-model failover & JSON-mode retry
  - Built-in non-secret **AI Runtime Diagnostics** panel inside Settings (reports source, build type, and config readiness without ever exposing secrets).

### What Chaos AI Powers
- **App Explainer & Auto-Categorizer** for taming huge app drawers
- **Dream Theme** & **Dream Page Mood** palette/vibe generators
- **Code Vault:** auto-fill title/description/tags/folder, detect language + clean/format, explain, and transform
- **Prompt Vault:** identity generation and prompt body optimization
- **Command Search Interpreter** for natural-language launcher commands
- **AI Shelf Digest** to summarize what you've dropped on your Shelf
- **AI Dust Verdicts** on neglected apps inside Dust Collector Radar

---

## MCP Servers (Streamable HTTP)

Located right under **Settings → Chaos AI Engine**, Blackout Home includes a built-in **Streamable HTTP MCP (Model Context Protocol) JSON-RPC 2.0 client** (`McpHttpClient`):

- **Connect to remote Streamable HTTP endpoints** with full handshake support: `initialize`, `notifications/initialized`, `tools/list`, `tools/call`, and `Mcp-Session-Id` header propagation.
- **Handles both plain JSON and SSE (`text/event-stream`)** server responses.
- **Standard `{"mcpServers": {...}}` JSON Import & Export** compatible with desktop MCP configs (Cursor / Claude / Codex style).
  - Sensitive headers (auth/token/key/secret/cookie/bearer) are masked in UI summaries and **redacted as `<REDACTED>` by default** on export.
  - Desktop-only `stdio` entries (`npx`, `uvx`, local binaries) are clearly flagged and preserved as **reference-only** since Android's sandbox cannot spawn desktop CLI binaries.
- **Live Test & List Tools** button and an interactive **Run MCP Tool** dialog right inside Settings.
- Server definitions persist locally in `SettingsDataStore`.

---

## Dashboard Cards & Clocks

Drop rich `5×2` command cards directly onto any home grid page:

| Card | What It Shows |
| :--- | :--- |
| **System Telemetry** | Live Battery, RAM, Storage, and Wi-Fi/Cellular link status |
| **Eviction & Vault HUD** | Unsorted inbox backlog, sorted progress, and Vault trigger |
| **Home Shelf Feed** | Pinned notes, URLs, and quick Shelf capture |
| **RSS / Atom News** | Live headlines from your custom RSS & Atom feeds |
| **Media & Audio Deck** | Play/Pause, Skip, Audio Route, and Stream Volume controls |
| **Hardware Switchboard** | Flashlight, Ringer, Notification Shade, Grid Lock & OS panels |
| **Chaos Focus Timer** | Persistent `5m / 15m / 25m / 45m` sprint timer |
| **Top Chaos Rotation** | Auto-ranked Top 5 most-launched apps with launch counts |
| **Calendar Agenda** | Upcoming events from Android Calendar (runtime permission-gated) |
| **Local Weather** | Free Open-Meteo forecasts via city search (**no GPS required**) |

### Clock Styles
`Digital` · `Typewriter` · `Nixie` · `Minimal` · `Analog Radar` · `Binary HUD`

---

## Themes, Typography & Tactile Feel

### Built-In Presets
| Preset | Palette | Texture | Default Settings Layout |
| :--- | :--- | :--- | :--- |
| **Void Black / Blood Oath** *(default)* | `#0B0F0F` / `#1A1C1E` / `#981518` | Grunge Metal | Raw Terminal |
| **Gunmetal & Ash** | `#141517` / `#2A2B2E` / `#4E4B51` | Static Grain | Card Stack |
| **Stealth Clean** | `#0F1115` / `#181B22` / `#A8A9AD` | None | Minimal List |
| **Amber Terminal** | `#0A0906` / `#18150F` / `#FFB300` | Static Grain | Raw Terminal |
| **Scorched Manuscript** | `#130D0A` / `#241914` / `#E86A33` | Burnt Paper | Sidebar |

### Deep Visual Customization
- **Fonts:** System Default, Space Grotesk, JetBrains Mono, Oswald Condensed, Rajdhani HUD, plus **custom local font uploads** (`CustomFontStorage`).
- **Icon Packs & Treatments:** Original/Pack, Monochrome Ash, Blood Oath Duotone, Obsidian Frame (`IconPackManager`).
- **Icon Shape Masks:** Original, Circle, Squircle, Cut Corner, Hexagon.
- **Wallpaper Modes:** Theme Solid (OLED), System / Live Wallpaper, or Custom Image with blur & scrim effects.
- **Quicktheme Extractor** to pull palettes straight from images.
- **Live Notification Badges:** Off, Tactical Dot, or Count & Status (configurable corner placement via `BlackoutNotificationListenerService`).
- **Adaptive Layouts:** Supports phones, foldables, and tablets (with sidebar Settings layout on wide screens).

---

## Chaos Labs & Power Tools

Opt-in experimental features tucked inside **Settings → Chaos Labs**:
- **Quick-Note Capture** directly from Command Search (`> note`, `shelf:`)
- **Extra Instant Tools** (`Vol`, `Speed`, `Tip`, `Dice`)
- **Dust Collector Radar** to spot neglected apps gathering dust
- **AI Dust Verdicts (On Tap)** for quick keep/archive/uninstall nudges

---

## Architecture & Tech Stack

- **UI:** Kotlin (`2.4.21`), Jetpack Compose (Material 3, BOM `2024.09.00`), adaptive layouts
- **State & Persistence:** MVVM (`ViewModel` + `StateFlow`), **Room v8** (`LauncherDatabase` with migrations), **Jetpack DataStore Preferences** (`SettingsDataStore`)
- **Networking & Serialization:** OkHttp `4.10.0`, Retrofit `2.12.0`, Moshi `1.15.2`, `org.json`
- **Images:** Coil Compose `2.7.0`
- **AI:** Firebase AI Logic (`firebase-bom 35.1.0`, App Check) + OpenRouter REST fallback
- **MCP:** Custom Streamable HTTP JSON-RPC 2.0 + SSE client (`core/mcp`)
- **Testing:** JUnit 4, Kotlinx Coroutines Test, Robolectric `4.16.1`
- **Build:** AGP `9.1.1`, KSP `2.3.14`, `compileSdk 36`, `targetSdk 36`, `minSdk 24`

### Project Layout
```text
app/src/main/java/com/example/
├── core/
│   ├── ai/          # ChaosAiEngine, OpenRouterClient, Vault/Dust/Advanced AI features
│   ├── data/        # Room v8 DB, DAOs, Entities, SettingsDataStore, Backup & Undo
│   ├── icons/       # IconCache, IconPackManager
│   ├── mcp/         # Streamable HTTP MCP client & mcpServers JSON codec
│   ├── rss/         # RSS / Atom feed repository
│   ├── search/      # CommandSearchHelper, DustCollectorHelper
│   ├── security/    # VaultSecurity (salted SHA-256 PIN hashing)
│   ├── telemetry/   # Device telemetry & Calendar agenda reader
│   ├── theme/       # Theme presets, fonts, Quicktheme extractor, Shapes
│   ├── vault/       # GitHubVaultSync, SyntaxHighlighter, Prompt variables & images
│   ├── weather/     # Open-Meteo client (no GPS required)
│   ├── widgets/     # AppWidgetHost & widget stacks
│   └── window/      # Gesture, media, device controls & launch helpers
├── feature/
│   ├── apps/        # App Inspector & swipe-up action picker
│   ├── drawer/      # App Drawer, Command HUD, SpeedSort Blitz, Dust Radar
│   ├── edge/        # Edge Panels overlay
│   ├── folders/     # Folder overlay, inspector, covers & nested apps
│   ├── home/        # StrictGridPage, Dock, Scrub Bar, Dashboard Cards & Clocks
│   ├── pages/       # Page Manager & Page Mood editor
│   ├── quickmenu/   # Quick Menu & Workspace Profiles
│   ├── settings/    # Full Settings suite (Style, Behavior, Dock, AI, MCP, Labs)
│   ├── shelf/       # Home Shelf sheet, AI Digest & RSS Reader
│   ├── vault/       # Code Vault, Prompt Vault, Hidden Vault & GitHub repo dialog
│   ├── weblinks/    # Custom web link creator
│   └── widgets/     # Widget picker & resize dialog
├── notifications/   # BlackoutNotificationListenerService
├── receivers/       # PinShortcutActivity & ShareToShelfActivity
└── ui/              # MainScreen, MainViewModel & Material 3 theme
```

---

## Environment & Build Setup

Optional keys are managed via `.env` (see `.env.example`) using the Secrets Gradle Plugin—**never hardcode keys in source code**:

```properties
# Optional: OpenRouter free models fallback (also configurable inside Launcher Settings)
OPENROUTER_API_KEY=your_openrouter_key

# Optional: Fine-grained GitHub PAT for private Code, Prompt & Shelf vault backups
GITHUB_FG_TOKEN=your_github_fg_token

# Optional: Classic GitHub PAT fallback for private repo backup & creation
GITHUB_TOKEN=your_github_classic_token
```

> **Note:** You can also enter an OpenRouter key or per-vault GitHub token directly inside the app's Settings / GitHub Sync dialogs. Sensitive values are never displayed in diagnostics or exported MCP configs.

---

## Permissions & Privacy

Blackout Home requests only the permissions tied to real launcher features:

| Permission | Purpose |
| :--- | :--- |
| `QUERY_ALL_PACKAGES` | Enumerate 1,000+ installed apps reliably on Android 11+ |
| `BIND_APPWIDGET` | Host native Android widgets on home grid pages |
| `VIBRATE` | Tactile haptics on long-press and grid snaps |
| `ACCESS_NETWORK_STATE` | Link status on System Telemetry card |
| `INTERNET` | RSS feeds, Open-Meteo weather, GitHub backup, AI fallback & MCP HTTP servers |
| `EXPAND_STATUS_BAR` | Swipe-down gesture to pull down the notification shade |
| `READ_CALENDAR` *(runtime-gated)* | Optional Calendar Agenda dashboard card |
| `NotificationListenerService` *(opt-in)* | Live notification counts & tactical dots on icons/folders |

No GPS/location permission is needed for weather (Open-Meteo uses city search), and all launcher data stays local on-device unless you explicitly configure GitHub backup, AI providers, RSS feeds, or MCP servers.

---

## Running Tests

Run the local JVM + Robolectric test suite:

```bash
./gradlew :app:testDebugUnitTest
```

Unit tests cover vault serialization and GitHub index paths, syntax highlighting and language detection, AI diagnostics & secret non-leakage, permanent vault page protection, Room DAO CRUD, isolated per-vault DataStore configs, and MCP JSON import/export, header redaction, URL validation, SSE/JSON-RPC parsing, and persistence.

---

<div align="center">

**Built for people who refuse boring launchers.**

</div>
