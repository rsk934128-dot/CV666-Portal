<div align="center">

<img src="docs/images/portal_banner.jpg" alt="CV666 Portal Hero Banner" width="100%" />

<br />

<img src="app/src/main/res/drawable-nodpi/ic_portal_emblem_1796143742853.jpg" alt="CV666 Portal Emblem" width="96" />

# CV666 Portal

**Modern Android Gaming Lobby, Built-in Arcade Mini-Games & Secure Web Portal**

*জেটপ্যাক কম্পোজ, ফায়ারবেস ক্লাউড সিঙ্ক এবং Vercel পোর্টাল ইন্টিগ্রেশনসহ একটি পূর্ণাঙ্গ অ্যান্ড্রয়েড অ্যাপ*

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Material 3](https://img.shields.io/badge/UI-Material%20Design%203-00BFA5?style=for-the-badge&logo=materialdesign&logoColor=white)
![Firebase](https://img.shields.io/badge/Backend-Firebase%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)

</div>

---

## ✨ Visual Showcase | অ্যাপের প্রিভিউ

<table>
  <tr>
    <td width="50%" align="center">
      <img src="docs/images/arcade_showcase.jpg" alt="CV666 Built-in Arcade Games" width="100%" />
      <br />
      <b>Built-in CV666 Arcade Mini-Games</b><br />
      <sub>Lucky Wheel, Dice Clash &amp; Treasure Pick with instant virtual coin rewards</sub>
    </td>
    <td width="50%" align="center">
      <img src="app/src/main/res/drawable-nodpi/img_portal_hero_1796143743476.jpg" alt="CV666 Portal Lobby Artwork" width="100%" />
      <br />
      <b>Live Vercel &amp; Web Portal Hub</b><br />
      <sub>Instant access to <code>cv666-portal.vercel.app</code> &amp; synced shortcuts</sub>
    </td>
  </tr>
</table>

---

## 🚀 Key Features | মূল ফিচারসমূহ

- **🎮 Built-in Instant Arcade Games (অ্যাপের ভেতরেই গেম):**
  - **CV666 Lucky Wheel:** 8-slot animated prize wheel awarding virtual coins & points.
  - **CV666 Dice Clash:** Predict Low (`2–6`), Lucky `7`, or High (`8–12`) with spring-animated twin dice.
  - **CV666 Treasure Pick:** Flip 2×3 mystery treasure cards to collect bonus coins.
- **🌐 Live Web Portal Integration (Vercel ও ওয়েব পোর্টাল):**
  - Direct launch to [`https://cv666-portal.vercel.app/`](https://cv666-portal.vercel.app/) and [`https://www.cv666.net/m/login`](https://www.cv666.net/m/login) inside a secure HTTPS WebView with crash recovery, navigation controls, and custom shortcut pinning.
- **☁️ Cloud Sync & Google Sign-In (ক্লাউড সিঙ্ক):**
  - One-tap Google authentication using **Jetpack Credential Manager** and real-time **Firebase Firestore** wallet, score, and lobby shortcut syncing.
- **🛡️ Admin Control & Appearance (অ্যাডমিন ও থিম কন্ট্রোল):**
  - Password-protected Admin Dashboard to update broadcast notices and HTTPS portal URLs, plus **System / Light / Dark** Material 3 theming.

---

## 📦 GitHub APK Build & Release | গিটহাব থেকে APK ডাউনলোড ও রিলিজ

This repository includes an automated GitHub Actions workflow (`.github/workflows/release-apk.yml`) that runs JVM unit tests and builds an installable Android APK:

1. **Automatic Build on Push:** Pushing to `main` / `master` builds the APK and uploads it under **Actions → Artifacts**.
2. **Publish a GitHub Release:** Push a version tag (for example, `v1.0.0`) or run the workflow manually from the **Actions** tab with a release tag to publish the `.apk` directly on the **Releases** page.
3. **Firebase & Signed Release Secrets (Optional):** Add secrets in **Settings → Secrets and variables → Actions**:
   - `GOOGLE_SERVICES_JSON` (or `GOOGLE_SERVICES_JSON_BASE64`) — Contents of `app/google-services.json` so Google Sign-In and Firestore work in GitHub-built APKs
   - `RELEASE_KEYSTORE_BASE64` — Base64-encoded upload keystore (`.jks`, key alias `upload`)
   - `STORE_PASSWORD` — Keystore password
   - `KEY_PASSWORD` — Key password

> If release signing secrets are not set, the workflow automatically builds a valid Debug APK signed with the repository's configured `debug.keystore.base64`.

---

## 🛠️ Tech Stack | ব্যবহৃত প্রযুক্তি

| Component | Technology |
| :--- | :--- |
| **UI & Design** | Jetpack Compose, Material Design 3, Edge-to-Edge |
| **Architecture** | MVVM, `StateFlow`, Kotlin Coroutines |
| **Auth & Cloud DB** | Firebase Auth, Credential Manager (Google Sign-In), Cloud Firestore |
| **Web Portal** | Android `WebView` with HTTPS validation & renderer recovery |
| **CI / CD** | GitHub Actions (`release-apk.yml`), Gradle `9.3.1`, JDK `21` |

---

## 📬 Support | সাপোর্ট ও যোগাযোগ

- **Portal Domain:** `cv666-bdt.firebaseapp.com`
- **Live Hub:** [`https://cv666-portal.vercel.app/`](https://cv666-portal.vercel.app/)
- **Developer Support:** `cv666mjl@gmail.com`
