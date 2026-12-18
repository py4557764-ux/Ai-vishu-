# AI Vishu

Native Android floating pet. No login or signup. Package com.aivishu.app. Android 10+; target Android 16.

## Architecture
Separate UI, overlay, pet rendering, audio, voice, command execution, notification reactions and settings behind interfaces. Version local settings and migrate on upgrade. No mandatory root or Shizuku.

## Features
- Seven selectable pets: robot, orb, cat, ghost, dragon, astronaut, alien. One active pet. Drag, head pat, single tap reaction, double tap voice, long press settings.
- Idle, listening, thinking, speaking, happy, sad, sleep and greeting animations. Offline varied sound effects per pet and event; volume and quiet controls.
- Unlock greeting, charging and battery reactions, optional movement and gaming hide.
- Optional local wake word (Hey Nanu or configurable supported name); foreground microphone service with explicit consent. Double tap voice remains available independently. Android restrictions apply.
- Local torch, volume and app launch commands; restricted Wi-Fi settings via system panel. Gemini optional for conversation, with user-provided API key protected by Android Keystore. Never commit secrets.
- Opt-in notification listener, per-app reactions, app icons, throttling, optional read aloud. No notification content sent to AI by default.
- Local preferences, no authentication, no required cloud account in app.

## Delivery stages
1. Buildable Android shell and overlay.
2. Pet gallery, animation and audio.
3. Voice, commands and optional Gemini.
4. Wake word and notification reactions.
5. Android 16 device testing, battery tuning and CI APK.

Status: specification only; implementation and testing pending.
