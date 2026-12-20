# Changelog

All notable changes to **Shibma Universal Remote** (*Initiated by Shivam*) are documented in this file.

## [v1.0.0] — 2026-12-20

### Added
- **Initial Universal Release (`com.shibma.remote`):** Separate companion remote app alongside **Shibma Launcher** and **CARO TV Remote**.
- **Saved Multi-TV Profiles:** Save, edit, delete, and switch between multiple TVs, TV boxes, projectors, and soundbars.
- **5 Connection Methods:**
  - **Google / Android TV Remote Protocol v2:** Auto-discovery + 6-character PIN pairing (`:6467`) + control, IME text input, and streaming app links (`:6466`) with zero Developer Mode required.
  - **Universal Wi-Fi ADB:** RSA-2048 authentication (*"Allow debugging?"* prompt), mDNS + LAN scan, binary `event0` probe, and universal `input keyevent` fallback.
  - **Bluetooth HID (Android 9+):** Composite Keyboard, Media, Mouse, and horizontal `AC Pan` scrolling.
  - **Multi-Brand IR Blaster Engine:** Built-in profiles for Samsung (`NECx2`), LG (`NEC`), Sony Bravia (`SIRC`), TCL, Hisense, Xiaomi / Mi TV, Philips (`RC5`), Panasonic (`Kaseikyo`), Roku, CARO TV (`0x4040`), and Generic TV Boxes — plus **IR Power Fallback** and **Custom Pronto Hex** overrides.
  - **Shibma Launcher UDP Bridge (`:5566`):** Low-latency Air Mouse, Hold & Drag, vertical/sideways scroll, and gestures.
- **Clean Multi-Page Liquid Glass UI:** Single floating top bar with TV/Mode switcher, **Remote / Pointer / Tools / Settings** floating bottom dock with live nav-bar insets, sticky immersive full-screen mode, Full-Screen Touchpad & Air Mouse, live Voice Typing, 4 theme styles, 120 Hz preference, and crisp click-only haptics.
