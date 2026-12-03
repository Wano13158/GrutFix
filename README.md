# GrutFix (Telegram Xposed Module)

> **[🇺🇦 Українська версія (Ukrainian)](README.uk.md)**

A modern Xposed module for the official Android Telegram client built on **libxposed API 102** (inspired by TGSpeed+ / AyuGram / NoAdsTelegram), featuring an embedded **«grut-fix»** settings menu directly inside Telegram.

---

## 🚀 Features

1. **🗑️ Anti-Delete Messages:**
   - Hooks `TL_updateDeleteMessages` and `TL_updateDeleteChannelMessages` so deleted messages stay visible in chats.
2. **🔓 No-Forwards & Copy Bypass:**
   - Enables forwarding, text copying, and saving photos/videos from restricted channels (`noforwards`).
3. **📸 Screenshot Restriction Bypass (`FLAG_SECURE`):**
   - Hooks `Window.setFlags` and `addFlags` app-wide, allowing screenshots and screen recording in secret chats, disappearing media, and protected channels.
4. **🛑 AdBlock:**
   - Removes sponsored messages in channels (`ChatActivity.addSponsoredMessages`, `MessagesController.getSponsoredMessages`).
5. **👻 Ghost Mode:**
   - **Ghost Typing:** hides the "typing…" status.
   - **Ghost Stories:** hides story view receipts.
   - **Ghost Read:** optional toggle to stop sending read receipts.
6. **⭐ Local Telegram Premium:**
   - Unlocks story downloading, premium icons, and client-side UI perks.
7. **⏳ Save Disappearing Media:**
   - Disables self-destruction for secret chat photos and videos.

---

## ⚙️ In-App Settings

A **«grut-fix»** entry is automatically injected into **Telegram Settings** under *Data and Storage*, opening a native BottomSheet with live toggles (no restart required).

---

## 🛠️ Build & Installation (LSPosed / Vector)

1. **Build the APK:**
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`
2. **Install Xposed Framework (Vector):**
   - Recommended LSPosed fork: **[Vector v2.2 (3080)](https://github.com/JingMatrix/Vector/releases/download/v2.2/Vector-v2.2-3080-Release.zip)**
3. **Activate GrutFix:**
   - Install `app-release.apk`.
   - Open **Vector / LSPosed** and enable the **GrutFix** module.
   - Select scope: **`org.telegram.messenger`** (Official Telegram / Direct APK / Beta).
   - **Force Stop** Telegram and reopen it.

---
> 🌐 **[Перейти до українського опису →](README.uk.md)**
