<p align="center">
  <img src="https://raw.githubusercontent.com/0xrohitsen/safar-browser/main/app/src/main/res/drawable/img_chrome_browser_icon_1787100782617.jpg" alt="Safar Browser Logo" width="120" height="120" style="border-radius: 28px;" />
</p>

<h1 align="center">Safar Browser</h1>

<p align="center">
  <b>Ultra-Fast • Privacy-First • Native Multi-Proxy Engine • Web3 Ready</b>
</p>

<p align="center">
  <a href="https://github.com/0xrohitsen/safar-browser/releases/latest">
    <img src="https://img.shields.io/github/v/release/0xrohitsen/safar-browser?color=6366F1&label=Release&style=for-the-badge" alt="Latest Release">
  </a>
  <a href="https://github.com/0xrohitsen/safar-browser/releases/latest">
    <img src="https://img.shields.io/badge/APK%20Size-7.1%20MB-10B981?style=for-the-badge" alt="APK Size">
  </a>
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-F59E0B?style=for-the-badge" alt="Platform">
  <img src="https://img.shields.io/badge/Kotlin-2.2%2B-7C3AED?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-06B6D4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-EC4899?style=for-the-badge" alt="License">
  </a>
</p>

<p align="center">
  <a href="https://github.com/0xrohitsen/safar-browser/releases/download/v1.1.0/SafarBrowser-v1.1.0.apk">
    <img src="https://img.shields.io/badge/⬇%20DOWNLOAD%20OFFICIAL%20APK-v1.1.0%20(Direct)-4F46E5?style=for-the-badge&logo=android&logoColor=white" height="42" alt="Download Official APK">
  </a>
</p>

---

## ⚡ Overview

**Safar Browser** is an open-source, ultra-lightweight, and privacy-focused Android browser crafted with modern **Jetpack Compose** and **Material 3**. Designed for performance and security, it comes packed with a multi-protocol proxy engine, real-time smart autocomplete, automated tracker & ad blocking, DNS-over-HTTPS (DoH), and Web3 dApp connectivity.

---

## 🌟 Key Highlights

### 🛡️ Multi-Protocol Proxy Routing & Auto-Detection
- **Supported Protocols**: HTTP, HTTPS, SOCKS4, and SOCKS5 with raw CONNECT and preemptive Basic authentication.
- **Auto-Detect Provider & Country**: Automatically resolves provider names (*Oxylabs*, *Webshare*, *Bright Data*, *Smartproxy*, *IPRoyal*, etc.) and public IP geolocation with country flag emojis (*Oxylabs - United Kingdom 🇬🇧*).
- **SSL Unblocker Support**: Seamless HTTPS support for proxy unblockers and custom CAs.
- **Latency & Ping Testing**: Live testing of proxy speed, availability, and public IP lookup.
- **Per-Tab & Global Proxy**: Seamlessly isolate proxies per browsing tab or route entire browser traffic.

### 🔍 Smart Autocomplete & Quick Navigation
- **Real-Time Suggestions**: Instant domain resolution for popular & Web3 websites.
- **Multi-Source Match**: Bookmarks (⭐️), Visited History (🕒), and Live Search Queries (🔍).
- **Fast Fill Arrow**: Quickly complete search terms without submitting.

### ⚡ Built-in Ad & Tracker Blocker
- Eliminates intrusive ads, popups, cryptominers, and tracking scripts.
- Decreases page load time and saves mobile data.

### 🔒 Encrypted DNS-over-HTTPS (DoH) & Incognito Mode
- Prevents ISP snooping and DNS poisoning.
- Built-in one-tap providers: **Cloudflare**, **Google DNS**, **AdGuard**, **Quad9**, and **Mullvad**.
- Strict Incognito browsing with private keyboard mode and zero search/history persistence.

### 🦊 Web3 & dApp Compatibility
- Injected `ethereum` provider standard (`EIP-1193`).
- Seamless connectivity with decentralized finance (DeFi), NFT marketplaces, and Web3 applications.

### 📥 High-Speed Download Manager
- Background multi-threaded file download manager with progress tracking and pause/resume.

---

## 📥 Official Download

| Variant | Architecture | Size | Direct Link |
| :--- | :--- | :--- | :--- |
| **Safar Browser v1.1.0 (Universal Release)** | `arm64-v8a`, `armeabi-v7a`, `x86_64` | **7.1 MB** | [⬇️ Download SafarBrowser-v1.1.0.apk](https://github.com/0xrohitsen/safar-browser/releases/download/v1.1.0/SafarBrowser-v1.1.0.apk) |

> 💡 **Release Verification**: All official releases are signed with APK Signature Scheme v2.

---

## 🛠️ Tech Stack & Architecture

```
app/
 ├── data/
 │    ├── adblock/       # Ad & script blocking filter engine
 │    ├── dns/           # DNS-over-HTTPS (DoH) resolver
 │    ├── download/      # Custom download manager
 │    ├── local/         # Room Database (DAOs, Encrypted store, Autocomplete engine)
 │    ├── model/         # Data contracts and domain models
 │    ├── proxy/         # OkHttp Proxy Manager & SOCKS handler
 │    └── wallet/        # Web3 JavaScript bridge & Ethereum provider
 ├── ui/
 │    ├── components/    # Jetpack Compose screens, sheets & widgets
 │    ├── theme/         # Material 3 dark/light dynamic theme tokens
 │    └── MainBrowserViewModel.kt
 └── MainActivity.kt
```

- **Framework**: Jetpack Compose + Material Design 3
- **Language**: Kotlin 2.2+
- **Architecture**: MVVM + Clean Architecture + StateFlow
- **Database**: Room Database (SQLite)
- **Networking & DNS**: OkHttp 4 + DoH Encrypted Engine
- **Bytecode Optimizer**: Android R8 / ProGuard (Code & Resource Shrinking)

---

## 🏗️ Building from Source

### Prerequisites
- Android Studio Ladybug / Meerkat or Command Line Tools
- Android SDK 36 (minSdk 24)
- JDK 17+

### 1. Clone the repository
```bash
git clone https://github.com/0xrohitsen/safar-browser.git
cd safar-browser
```

### 2. Configure Signing (Optional)
```bash
cp key.properties.example key.properties
# Edit key.properties with your keystore credentials
```

### 3. Build Debug or Release APK
```bash
# Build Debug APK
./gradlew assembleDebug

# Build Signed Release APK
./gradlew assembleRelease
```
The output APK will be located at:
`app/build/outputs/apk/release/app-release.apk`

---

## 🤝 Contributing

Contributions, issues, and feature requests are welcome!
Feel free to check the [issues page](https://github.com/0xrohitsen/safar-browser/issues).

1. Fork the Project
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

---

## 📄 License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for more information.

---

<p align="center">
  Crafted with ❤️ by <a href="https://github.com/0xrohitsen">0xrohitsen</a>
</p>
