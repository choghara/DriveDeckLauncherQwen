# 🚗 DriveDeckLauncherQwen

A lightweight, premium Android car launcher optimized for **2GB RAM / 7-inch Android 13 head units**.
*Designed & developed in collaboration with Qwen AI.*

## ✨ Features

- 🎨 **Modern automotive UI** — Matte dark theme, high-contrast typography, large touch targets
- 🧭 **Smart Navigation Widget** — Live turn-by-turn instructions via notification listener (no WebView, saves ~80MB RAM)
- 🚀 **GPS Speedometer** — Real-time speed with satellite accuracy display
- 🌡️ **Live Weather** — Auto-fetches local conditions via Open-Meteo API
- 📱 **Memory-Safe App Drawer** — RecyclerView-based, handles 100+ apps without OOM crashes
- 🎵 **Media Controls** — Quick play/pause/skip for any audio app
- 📞 **One-Tap Dialer** — Direct access to phone
- ⚡ **Optimized for low-end hardware** — No live wallpapers, no heavy blurs, no 3D assets

## 📱 Requirements

- Android 6.0+ (API 23)
- Tested on Android 13, 2GB RAM, 7" landscape head units
- Screen orientation: Landscape

## 🔧 Installation

1. Download the latest APK from Releases or build from source
2. Install the APK
3. Press Home → Select **DriveDeck** as your default launcher
4. Grant **Location** permission for GPS/Weather
5. Grant **Notification Access** to "DriveDeck Nav Listener" for live navigation

## 🏗️ Build from Source

```bash
git clone https://github.com/YOUR_USERNAME/DriveDeckLauncherQwen.git
cd DriveDeckLauncherQwen
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## 📂 Project Structure