# ClackKeys

A tactile, privacy-first Android custom keyboard (`InputMethodService`) built with **Kotlin** and **Jetpack Compose** that pairs photorealistic vintage mechanical typewriter aesthetics with a full Gboard-style utility toolbar, 2-page feature drawer, inline autofill, and procedural offline sound synthesis.


---

## Highlights

### Tactile Mechanical Design & Keycap Physics
- **Exposed Steel Undercarriage (`Canvas`):** Individual carved vertical capsule slots, brushed cylindrical typebars with angled shadows, horizontal structural crossbars, and twin riveted hinge brackets beneath the bottom row that dip dynamically on keystrokes.
- **Photorealistic Chrome Keycaps:** Double-beveled metallic bezels with a recessed inner groove, concave porcelain key faces, subtle ambient drop shadows, and classic high-contrast serif legends (`Playfair Display`).
- **Low-Latency Spring Physics:** Built with `pointerInput` (`awaitEachGesture` / `awaitFirstDown`) instead of `clickable` so keys depress immediately (`3.5.dp`, `0.94f` scale, tighter shadow) and bounce back with `Spring.DampingRatioMediumBouncy`.
- **Vintage Numeric Keypad (`123`):** Automatically switches on numeric and phone fields (`TYPE_CLASS_NUMBER` / `TYPE_CLASS_PHONE`) with large round `1–9` keys (`ABC`–`WXYZ` sub-labels), `.`, `0`, and crimson Backspace—also previewable directly in the companion app.

### 4 Built-In Vintage Themes
Switchable from the companion app or live inside the keyboard's **Theme** drawer without leaving the current app:
1. **Minimal Chrome (Default):** Porcelain light-gray chassis (`#EAECED`), bright chrome rims, crisp white keys, dark serif legends, crimson Backspace (`#E12647`).
2. **Vintage Brass:** Espresso chassis, brushed brass rims, warm cream ivory keys, dark brown legends, burgundy Backspace.
3. **Classic Noir:** Matte charcoal steel chassis, silver chrome rings, jet-black keys, white legends, dark red Backspace.
4. **1950s Mint:** Pastel mint enamel chassis, polished silver rims, warm off-white keys, slate legends, terracotta Backspace.

### Offline Procedural Audio & Haptics
- **Zero-Asset Sound Engine (`AudioTrack`):** Synthesizes crisp PCM buffers in memory at startup (filtered noise bursts, steel/brass resonance, spacebar clunk, escapement backspace tick, and multi-partial carriage return bell) with subtle pitch variation (`0.94f–1.06f`) per keystroke.
- **4 Sound Packs:** *Classic*, *Heavy Brass*, *Soft Retro*, and *Silent*, plus a `0%–100%` Master Volume slider and a **Test Bell** button. Also includes an optional `SoundPool` hook to drop in recorded `res/raw` WAV files.
- **3 Haptic Strengths + Off (`VibratorManager` / `Vibrator`):** *Off*, *Light* (`8 ms`), *Medium* (`14 ms`), and *Heavy* (`22 ms` with double-pulse carriage return waveform). Safe amplitude-control checks for older devices.

### Utility Toolbar & 2-Page Feature Drawer
- **Adaptive Top Strip:** Smoothly switches between:
  - Offline 3-column predictive word suggestions (`"word"` | `suggestion` | `suggestion`) via `WordSuggester`
  - Android 11+ (API 30+) native **Inline Autofill** suggestion chips (`onCreateInlineSuggestionsRequest` / `onInlineSuggestionsResponse`)
  - 5 customizable pinned utility shortcuts
  - Live voice dictation status bar & ephemeral action toasts
- **2-Page `HorizontalPager` Drawer** (with pagination dots and an **Edit** button to customize pinned shortcuts):
  - **Page 1:** Theme Picker, Emoji Picker (search, categories, skin tones, persisted recents), Sticker Picker (`FileProvider` + `InputConnectionCompat.commitContent()`), GIF Picker (offline fallback cards + `GifRepository` interface), One-Handed Mode (dock left/right with flip & expand rail), and Precision Text Editing Pad (repeatable D-pad arrows, Shift-Select, Select All, Cut, Copy, Paste, Home/End).
  - **Page 2:** Share App, Interactive Height Resize (`180–340 dp` drag overlay), Next Language Layout, Autofill Toggle / Settings, and Feedback.
- **Additional Ergonomics:** Draggable Floating Keyboard mode, hold-to-repeat Backspace (`400 ms` delay, `55 ms` repeat), Shift + double-tap Caps Lock, smart Enter actions (`Search`, `Done`, `Send`, `Go`, `Next`, newline), and an airy bottom navigation bar (`Globe`, hide chevron, `Mic`).


---

## Companion Studio App (`MainActivity`)
- Live **2-step setup banner** detecting whether ClackKeys is enabled and selected as the active IME (refreshes automatically on `ON_RESUME`).
- **Typewriter Studio playground** with a live text field, Email/Password fields for testing native Inline Autofill, and an expandable in-app keyboard preview with a **QWERTY / Numpad 123** switcher.
- Controls for **Theme**, **Haptic Feedback**, **Sound Pack & Volume**, **Show Mechanical Levers**, **Keyboard Height**, **Language Layout**, **One-Handed Mode**, **Toolbar Shortcut Customizer**, and optional **Microphone Permission**.

---

## Permissions & Privacy

No keystroke logging, analytics, ads, or cloud sync. Typing, themes, haptics, clipboard history, emojis, stickers, text editing, and sound synthesis run locally on-device.

| Permission | Purpose | Notes |
| --- | --- | --- |
| `VIBRATE` | Keystroke haptics | Install-time permission |
| `RECORD_AUDIO` | On-demand Voice Typing | Optional; falls back to system voice IME picker if denied |
| `INTERNET` | Future live GIF / Translate providers | Strictly isolated to repository interfaces; offline fallbacks work out of the box with no API keys |

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml                  # IME service, FileProvider, permissions & queries
├── res/
│   ├── font/                            # Bundled Playfair Display, Courier Prime, Plus Jakarta Sans
│   ├── xml/
│   │   ├── method.xml                   # supportsInlineSuggestions + 3 keyboard subtypes
│   │   └── file_paths.xml               # FileProvider paths for stickers/ & gifs/
│   └── values/strings.xml
└── java/com/example/
    ├── ThemeModels.kt                   # 4 themes, enums, layouts, settings & key models
    ├── KeyboardPreferences.kt           # Jetpack DataStore persistence
    ├── HapticManager.kt                 # VibratorManager / Vibrator tactile profiles
    ├── TypewriterSoundEngine.kt         # Procedural AudioTrack synthesis + SoundPool hook
    ├── ClipboardRepository.kt           # Local clipboard listener + pinned item persistence
    ├── UndoManager.kt                   # Word-coalesced Undo stack + Ctrl+Z fallback
    ├── MediaRepositories.kt             # StickerRepository, GifRepository, TranslatorRepository, EmojiCatalog
    ├── WordSuggester.kt                 # Offline predictive word suggestion helper
    ├── TypewriterChromeRenderer.kt      # Carved slots, steel typebars, crossbars & hinge brackets Canvas
    ├── TypewriterKeyboardUI.kt          # Chrome keycaps, spring physics, Numpad, One-Handed & Floating modes
    ├── ToolbarAndDrawerUI.kt            # Suggestion/toolbar strip, 2-page drawer & all utility panels
    ├── TypewriterImeService.kt          # ComposeView-hosted InputMethodService + Inline Autofill + Voice + commitContent
    ├── MainActivity.kt                  # Material 3 companion setup & customization studio
    └── ui/theme/                        # Material 3 Color, Type & Theme tokens
```

---

## Getting Started

### Requirements
- **Android Studio** (Meerkat / latest stable supporting AGP 9.1+)
- **JDK 11+**
- Android device or emulator running **Android 8.0 (API 26)** or higher (Android 11 / API 30+ recommended for Inline Autofill)


### Enable ClackKeys on Your Device
1. Launch **ClackKeys**.
2. Tap **Step 1 → Open Settings** and toggle **ClackKeys Typewriter** on.
3. Tap **Step 2 → Choose Keyboard** and select **ClackKeys Typewriter**.
4. Test typing, themes, Inline Autofill, and the Numpad directly inside the **Typewriter Studio** card.

---

## Extending

- **Real recorded key sounds:** Place `.wav` files in `app/src/main/res/raw/` and pass their resource map to `TypewriterSoundEngine(context, optionalRawResIds)`.
- **Live GIF search:** Set a Tenor/Klipy key via `BuildConfig.TENOR_API_KEY` (or your Secrets setup) and implement `GifRepository` to fetch remote GIFs alongside the existing offline fallback.
- **On-device ML Kit Translation:** Swap `OfflineTranslatorRepository` for an ML Kit-backed implementation of `TranslatorRepository` inside `TypewriterImeService.kt`.

---

## Screenshots
<img width="360" height="346" alt="Screenshot 2026-12-31 142424" src="https://github.com/user-attachments/assets/9ae35228-49eb-4f66-ad57-5d0e6d95c077" />
<img width="361" height="290" alt="Screenshot 2026-12-31 142450" src="https://github.com/user-attachments/assets/c6cb9a30-abeb-492e-b60d-9187ee8ac401" />
<img width="359" height="269" alt="Screenshot 2026-12-31 142506" src="https://github.com/user-attachments/assets/cea5d234-de24-400e-b06b-6107f78eb51a" />
<img width="357" height="382" alt="Screenshot 2026-12-31 142925" src="https://github.com/user-attachments/assets/d023dbed-3e5b-43a7-8645-8d96642f8c37" />

---


