<p align="center">
  <img src="assets/shibma-universal-remote-logo.jpg" width="148" alt="Shibma Universal Remote Logo" />
</p>

# Shibma Universal Remote

[![Download Latest APK](https://img.shields.io/badge/Download-Latest%20APK-38BDF8?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Shibmagit/shibma-universal-remote/releases/latest/download/Shibma-Universal-Remote.apk)
[![Release](https://img.shields.io/github/v/release/Shibmagit/shibma-universal-remote?style=for-the-badge&color=0EA5E9)](https://github.com/Shibmagit/shibma-universal-remote/releases/latest)
[![Changelog](https://img.shields.io/badge/Changelog-v1.0.0-8B5CF6?style=for-the-badge)](CHANGELOG.md)
[![Initiated by Shivam](https://img.shields.io/badge/Initiated%20by-Shivam-10B981?style=for-the-badge)](https://github.com/Shibmagit)

**Initiated by Shivam** — One clean Android phone remote for **almost any TV or TV box**, built to pair naturally with **[Shibma Launcher](https://github.com/Shibmagit/shibma-launcher)** and compatible with Google TV, Android TV, Fire TV, Samsung, LG, Sony, TCL, Hisense, Xiaomi, Philips, Panasonic, Roku, and CARO TV boxes.

*(Looking specifically for the dedicated CARO TV box app with default `0x4040` codes? See **[CARO TV Remote](https://github.com/Shibmagit/caro-tv-remote)** — both apps install cleanly side by side.)*

---

## Screenshots

<p align="center">
  <img src="screenshots/01-remote.png" width="24%" alt="Remote" />
  <img src="screenshots/02-pointer-touchpad.png" width="24%" alt="Touchpad" />
  <img src="screenshots/03-tools.png" width="24%" alt="Tools" />
  <img src="screenshots/04-saved-tvs.png" width="24%" alt="Saved TVs" />
</p>
<p align="center">
  <img src="screenshots/05-media-colors.png" width="24%" alt="Media & Colors" />
  <img src="screenshots/06-numpad.png" width="24%" alt="Number Pad" />
  <img src="screenshots/07-settings.png" width="24%" alt="Settings" />
</p>

---

## Download & Install

1. Tap **[Download Latest APK](https://github.com/Shibmagit/shibma-universal-remote/releases/latest/download/Shibma-Universal-Remote.apk)** and save **`Shibma-Universal-Remote.apk`**.
2. Open the downloaded file on your Android phone and allow **Install unknown apps** if asked.
3. Open **Shibma Remote**, tap the **TV pill** at the top, and connect your TV in seconds:
   - **Google / Android TV (Recommended):** Tap **Scan Wi-Fi TVs**, pick your TV, and enter the **6-character code** shown on screen. *No Developer Mode needed.*
   - **Bluetooth (No Wi-Fi needed):** Pair your TV once in Android Bluetooth settings, then tap **Bluetooth TVs** in the app.
   - **Wi-Fi ADB:** Ideal for Android TV boxes and full cursor control. Approve the *"Allow debugging?"* prompt on your TV once.
   - **IR Blaster (Offline):** If your phone has an infrared sensor, open **IR Brand Setup**, pick your brand, tap **Test Power / Mute**, and save the code set that works.

---

## Main Features (`v1.0.0`)

- **Save Multiple TVs:** Add your living room TV, bedroom box, projector, or soundbar and switch between them in one tap.
- **Clean, Clutter-Free Pages:**
  - **Remote:** Everyday essentials — Power, Input, Mute, Settings, arrow pad with OK, Back/Home/Menu/Apps, Volume & Channel, plus quick **Media** and **Numpad** cards.
  - **Pointer:** Dedicated full-height **Touchpad** and **Air Mouse** screen with a **Full Screen** expand mode, vertical & sideways scroll, **Hold & Drag**, and 2/3-finger gestures.
  - **Tools:** Focused pages for **Saved TVs**, **Media & Color Keys**, **Number Pad**, **Streaming Apps & HDMI Inputs**, and **IR Brand Setup**.
  - **Settings:** Neat sub-pages for appearance, haptics, pointer/voice, screen & navigation bar, and updates.
- **Multi-Brand IR Setup & Custom Codes:** Ready-made codes for **Samsung, LG, Sony Bravia, TCL, Hisense, Xiaomi / Mi TV, Philips, Panasonic, Roku, Generic TV Boxes, and CARO TV**, plus support for pasting custom Pronto codes and optional **IR Power Fallback** to wake sleeping Wi-Fi TVs.
- **Voice Typing & Pop-Up Keyboard:** Speak or type searches straight to your TV in a clear pop-up box that never hides behind your phone's keyboard.
- **Full-Screen View & Liquid Glass Themes:** Automatically hides your phone's bottom navigation bar (swipe up anytime to peek), hugs the floating dock cleanly to the edge, and includes **Liquid Glass**, **Nothing OS**, **Compact**, and **Classic** styles with Light/Dark/AMOLED modes and custom colors.
- **Crisp Click Vibration:** Clean hardware tap haptics (separate switches for buttons and touchpad taps) that never buzz while scrolling.
- **Works Great with Shibma Launcher:** Enable the **Shibma Launcher UDP Bridge** on any saved TV for ultra-smooth Air Mouse aiming, Hold & Drag, and cross-app gestures.

See [CHANGELOG.md](CHANGELOG.md) for release notes.

---

## Technical Details (For Developers & Power Users)

Everything below covers protocols, cryptography, IR encoders, compatibility, and building from source.

### Supported Transports & Architecture
- **Package ID:** `com.shibma.remote` (`minSdk = 24`, `targetSdk = 35`, Kotlin + Jetpack Compose).
- **Android TV Remote Protocol v2 (`protocol/atv/`):**
  - Pure-Kotlin protobuf wire encoder/decoder (`ProtoWire.kt`) — zero protoc build dependency.
  - Pure-Kotlin RFC 5280 self-signed X.509 v3 RSA-2048 certificate generator (`SelfSignedCertGenerator.kt`) — zero BouncyCastle dependency.
  - TLS 6-hex-character pairing on port **`6467`** with SHA-256 certificate/modulus verification, plus TLS control, ping keep-alive, `RemoteImeBatchEdit` text input, and `RemoteAppLinkLaunchRequest` app launching on port **`6466`**.
- **Universal Wi-Fi ADB (`protocol/adb/`):**
  - Pure-Kotlin RSA-2048 ADB key manager (`AdbKeyManager.kt`) encoding Android's 524-byte `RSAPublicKey` struct and signing raw 20-byte `AUTH_TOKEN` challenges (`PKCS#1 v1.5 SHA-1` via `RSA/ECB/NoPadding`) to trigger standard *"Allow debugging?"* prompts on Android 8–15 TVs.
  - Auto-probes writable `/dev/input/event0` for `<5 ms` binary event injection, falling back cleanly to persistent `shell:input keyevent` / `input text` / `am start`.
- **Bluetooth HID (`protocol/bt/`):**
  - Android 9+ (`API 28+`) composite HID descriptor (`Keyboard + Consumer Media + Mouse + AC Pan 0x0238`).
- **Multi-Brand IR Engine (`protocol/ir/`):**
  - Pure-Kotlin waveform builders: `NEC` (`38 kHz`, 8-bit & extended 16-bit), `Samsung NECx2` (`38 kHz`), `Sony SIRC` (`40 kHz`, 12/15-bit, 3× repeat), `Philips RC5` (`36 kHz` Manchester with toggle bit), `Panasonic Kaseikyo` (`37 kHz`, 48-bit), and raw `Pronto Hex` (`0000`) parser.
  - Preloaded profiles in `IrBrandDatabase.kt` covering Samsung, LG, Sony Bravia, TCL, Hisense, Xiaomi / Mi TV, Philips, Panasonic, Roku, CARO TV (`0x4040`), and Generic Android TV Boxes.
- **Discovery (`discovery/TvDiscoveryManager.kt`):**
  - Combines `NsdManager` mDNS (`_androidtvremote2._tcp.` and `_adb._tcp.`) with parallel `/24` subnet probing on ports `6466` and `5555`.
- **Shibma Launcher UDP Bridge (`protocol/bridge/BridgeUdpClient.kt`):**
  - Compact zero-`org.json` UDP JSON packets (default port `5566`) for Air Mouse deltas, Hold & Drag, vertical/horizontal scroll, and gestures.
- **Insets, Sensors & Glass:**
  - Sticky immersive navigation bar hiding (`WindowInsetsControllerCompat` + legacy API 24–29 `IMMERSIVE_STICKY`, IME-safe, live `WindowInsets.navigationBars` dock padding).
  - Tilt-invariant 3D gyroscope/accelerometer Air Mouse (`ROTATION_VECTOR` fallback).
  - `GraphicsLayer` backdrop capture, Android 12+ `RenderEffect` blur, and Android 13+ AGSL `RuntimeShader` optical edge refraction (`LiquidGlassEngine.kt`).

### Building from Source
Open [`android-app/`](android-app/) in **Android Studio** (JDK 17, Android SDK 35), or run with Gradle 8.9:

```bash
cd android-app
gradle testDebugUnitTest assembleDebug
```

CI signing uses GitHub Actions Secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
