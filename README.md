# Vishu Pet
A standalone Android host for AntiGem's GPLv3 pet simulation and eight built-in vector pets. No AntiGem chat, shell, agents, servers or accessibility automation is bundled. Upstream: https://github.com/antigem/antigem (standalone branch). The original COPYRIGHT notices in source and LICENSE apply; the standalone host is also GPLv3. The app does not request Internet access.
Build: Java 17, Gradle 8.11.1, Android SDK 36, `gradle :app:assembleDebug`. GitHub Actions builds and exercises the overlay.

## Version 1.1
Unlock greeting uses Android's user-present event after screen-off, with bundled offline audio. Battery-full and charger-unplugged have separate on-pet reactions. Reactions and the greeting sound can be controlled in settings. Audio respects silent mode and Do Not Disturb.

Use `gradle -PpetSideBySide=true :app:assembleDebug` to build alongside 1.0 where the previous signing key is unavailable. In-place updates require the original signer. The offline greeting audio was made with Flite (slt voice) and a generated sine beep.

## Version 1.2
A short offline touch sound plays once per tap or double tap, with a separate toggle. It respects silent mode and Do Not Disturb. Reuse the same private signing key for subsequent APKs with this application ID.

The pet can be resized live with Small, Normal, and Large settings. Status bubbles use bold text and distinct high-contrast colors. Gesture and battery/message sounds are short, offline, and respect the separate sound switch.
