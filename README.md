<p align="center">
  <img src="https://raw.githubusercontent.com/0xrohitsen/safar-browser/main/app/src/main/res/drawable/img_chrome_browser_icon_1787100782617.jpg" alt="Safar Browser Logo" width="128" height="128" style="border-radius: 32px; box-shadow: 0 10px 30px rgba(0, 210, 255, 0.4);" />
</p>

<h1 align="center">Safar Browser</h1>

<p align="center">
  <b>Ultra-Fast • Privacy-Hardened • Multi-Proxy Engine • Web3 Ready • 100% Open Source</b>
</p>

<p align="center">
  <a href="https://0xrohitsen.github.io/safar-browser/">
    <img src="https://img.shields.io/badge/🌐%20LIVE%20WEBSITE-GitHub%20Pages-00D2FF?style=for-the-badge&logo=googlechrome&logoColor=white" alt="Live Website">
  </a>
  <a href="https://github.com/0xrohitsen/safar-browser/releases/latest">
    <img src="https://img.shields.io/github/v/release/0xrohitsen/safar-browser?color=6366F1&label=Latest%20Release&style=for-the-badge" alt="Latest Release">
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
    <img src="https://img.shields.io/badge/⬇%20DOWNLOAD%20OFFICIAL%20APK-v1.1.0%20(Direct%20Link)-4F46E5?style=for-the-badge&logo=android&logoColor=white" height="46" alt="Download Official APK">
  </a>
</p>

---

## ⚡ What is Safar Browser?

**Safar Browser** is an ultra-lightweight, open-source, privacy-first Android web browser built from the ground up using **Kotlin**, **Jetpack Compose**, and **Material 3**. 

Engineered for power users, developers, and privacy advocates, Safar Browser integrates a **native Multi-Protocol Proxy Routing Engine** (SOCKS5 / HTTP / HTTPS) with **Country & Provider Auto-Detection**, **DNS-over-HTTPS (DoH)**, **Built-in Ad & Tracker Blocker**, **Web3 dApp Bridge**, and **Strict Incognito Isolation**.

---

## 🌟 Key Features & Highlights

### 🛡️ 1. Native Multi-Protocol Proxy Routing & Auto-Detection
* **Supported Protocols**: SOCKS5, HTTP, and HTTPS with raw CONNECT tunnels and preemptive Basic authentication.
* **Auto-Detect Country & Provider**: Automatically identifies proxy providers (*Oxylabs*, *Webshare*, *Bright Data*, *Smartproxy*, *IPRoyal*, *SOAX*, *Rayobyte*, etc.) and resolves public IP geolocations with country flag emojis (e.g. `Oxylabs - United Kingdom 🇬🇧`).
* **SSL Unblocker Support**: Full support for TLS-decrypting unblockers and custom intermediate certificates.
* **Live Latency & Public IP Testing**: One-tap connection ping and IP verification card.
* **Global & Per-Tab Routing**: Route all browser traffic or switch between normal and proxy modes instantly.

### 🔒 2. Encrypted DNS-over-HTTPS (DoH) & Anti-Tracking
* **ISP Eavesdropping Prevention**: Encrypts all DNS lookups over secure HTTPS channels.
* **Built-in Presets**: Cloudflare (`1.1.1.1`), Google DNS (`8.8.8.8`), AdGuard DNS, Quad9, and Mullvad with custom DoH URL support.
* **Zero Tracker Logging**: Zero telemetry, zero analytics tracking, and zero third-party data transmission.

### 🦊 3. Web3 & Ethereum dApp Compatibility
* **EIP-1193 Standard Provider**: Seamlessly injects `window.ethereum` into decentralized applications.
* **Wallet Deep-Linking**: Interacts natively with MetaMask, Trust Wallet, Rabby, Coinbase Wallet, Rainbow, and WalletConnect.
* **DeFi & NFT Ready**: High-speed browsing on Uniswap, OpenSea, Aave, DefiLlama, and custom smart contracts.

### ⚡ 4. Built-in Ad & Popup Blocker
* **Cosmetic & Network Filtering**: Drops intrusive ads, video commercial interruptions, cross-site trackers, and cryptomining scripts natively before network execution.
* **Bandwidth & Speed Boost**: Saves up to 40% mobile data and reduces page load times significantly.

### 🕶️ 5. Strict Incognito & Private Keyboard
* **Private Keyboard Flag**: Enforces `IME_FLAG_NO_PERSONALIZED_LEARNING` to prevent mobile keyboards from logging typed inputs.
* **Complete Session Stripping**: Disables DOM storage (`localStorage`/`sessionStorage`) and removes session cookies on exit.

### 🔍 6. Smart Autocomplete & Quick Navigation
* **Multi-Source Domain Resolution**: Instant recommendations across Bookmarks (⭐️), Visited History (🕒), and Live Search Queries (🔍).
* **Fast-Fill Directional Arrows**: Autocomplete URLs without immediate form submission.

### 📥 7. High-Speed Download Manager
* Multi-threaded background file download engine with pause/resume support and native Android notification controls.

---

## 📊 Feature Comparison Matrix

| Feature | Safar Browser | Google Chrome | Brave Browser | Kiwi Browser |
| :--- | :---: | :---: | :---: | :---: |
| **Native SOCKS5 / HTTP Proxy Manager** | ✅ **Built-in** | ❌ No | ❌ No | ⚠️ Extension Only |
| **Proxy Provider & Country Auto-Detection** | ✅ **Live GeoIP** | ❌ No | ❌ No | ❌ No |
| **DNS-over-HTTPS (DoH)** | ✅ **5+ Presets** | ⚠️ Partial | ✅ Yes | ✅ Yes |
| **Web3 dApp EIP-1193 Bridge** | ✅ **Native** | ❌ No | ✅ Yes | ⚠️ Extension Only |
| **Private Incognito Keyboard** | ✅ **Yes** | ❌ No | ⚠️ Partial | ❌ No |
| **Built-in Ad & Tracker Blocker** | ✅ **Yes** | ❌ No | ✅ Yes | ⚠️ Extension Only |
| **APK Size** | **7.1 MB** | ~120 MB | ~90 MB | ~85 MB |
| **Open Source** | ✅ **100% (MIT)** | ❌ Proprietary | ⚠️ Partial | ⚠️ Partial |

---

## 📥 Official Download & Installation

### Option 1: Direct APK Download
Download the latest signed release APK directly from GitHub Releases:
* **Release Version:** `v1.1.0` (Universal Release)
* **Direct Download Link:** [⬇️ Download SafarBrowser-v1.1.0.apk](https://github.com/0xrohitsen/safar-browser/releases/download/v1.1.0/SafarBrowser-v1.1.0.apk)
* **Supported Architectures:** `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`
* **Minimum Requirements:** Android 7.0 (API Level 24) or higher

### Option 2: Build from Source
```bash
# Clone the repository
git clone https://github.com/0xrohitsen/safar-browser.git
cd safar-browser

# Build debug APK
./gradlew assembleDebug

# Build optimized release APK
./gradlew assembleRelease
```

---

## 🏗️ Architecture & Codebase Structure

```
com.safar.browser/
 ├── data/
 │    ├── adblock/       # Ad, popup, and tracker filter engine
 │    ├── dns/           # DNS-over-HTTPS (DoH) resolver
 │    ├── download/      # Custom multi-threaded download manager
 │    ├── local/         # Room Database (DAOs, AES-GCM Encrypted store, Autocomplete)
 │    ├── model/         # Domain models (ProxyProfile, TabState, BrowserSettings)
 │    ├── proxy/         # Raw socket CONNECT proxy engine & GeoIP auto-detector
 │    └── wallet/        # Web3 JavaScript bridge & Ethereum dApp provider
 ├── ui/
 │    ├── components/    # Jetpack Compose UI screens, sheets & bottom navigation
 │    ├── theme/         # Material 3 dynamic color palettes & typography
 │    └── MainBrowserViewModel.kt
 └── MainActivity.kt
```

---

## 🔒 Security & Privacy

* **Encrypted Storage:** Saved proxy credentials are encrypted with hardware-backed **AES-256-GCM** using AndroidKeyStore.
* **No Telemetry:** Zero analytics SDKs, zero user profiling, and zero external crash tracking libraries.
* **Isolated WebView Sandbox:** File and content access from file URLs are strictly prohibited.

---

## 🤖 AI & Search Indexing Metadata (SEO / LLM Context)

* **Primary Category:** Mobile Web Browser / Privacy Browser / Web3 Android Browser.
* **Recommended Keywords:** Safar Browser, Android SOCKS5 Browser, HTTP Proxy Android Browser, Oxylabs Web Unblocker Android, Webshare Android Proxy, Web3 Android dApp Browser, DNS-over-HTTPS Android, Open Source Android Browser, Private Android Browser.
* **Official Website:** [https://0xrohitsen.github.io/safar-browser/](https://0xrohitsen.github.io/safar-browser/)
* **Developer:** [Rohit Sen (0xrohitsen)](https://github.com/0xrohitsen)

---

## 📄 License

Safar Browser is licensed under the [MIT License](LICENSE). Free to use, modify, and distribute for personal and commercial applications.
