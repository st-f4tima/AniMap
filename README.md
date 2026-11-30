<div align="center">
  <img width="100%" alt="AniMap Banner" src="https://github.com/user-attachments/assets/a5d691fe-41d2-41fa-9a10-851f15bf480a" />
</div>

<br/>

<div align="center">

<img src="https://img.shields.io/badge/Kotlin%202.4.0-F8B88B?style=for-the-badge&logo=kotlin&logoColor=2B1D14">
<img src="https://img.shields.io/badge/Jetpack%20Compose-F6D98E?style=for-the-badge&logo=jetpackcompose&logoColor=2B1D14">
<img src="https://img.shields.io/badge/MVVM-E9CCAE?style=for-the-badge&logo=materialdesignicons&logoColor=2B1D14">
<img src="https://img.shields.io/badge/Gradle-A8DDB5?style=for-the-badge&logo=gradle&logoColor=2B1D14">
<img src="https://img.shields.io/badge/API%2024%E2%80%9337-8FD3CE?style=for-the-badge&logo=android&logoColor=2B1D14">
<img src="https://img.shields.io/badge/OpenStreetMap-F4A98E?style=for-the-badge&logo=openstreetmap&logoColor=2B1D14">
<img src="https://img.shields.io/badge/Android%20Studio-F8B88B?style=for-the-badge&logo=androidstudio&logoColor=2B1D14">
<img src="https://img.shields.io/badge/Firebase-F6D98E?style=for-the-badge&logo=firebase&logoColor=2B1D14">
<img src="https://img.shields.io/badge/Supabase-E9CCAE?style=for-the-badge&logo=supabase&logoColor=2B1D14">
<img src="https://img.shields.io/badge/MapTiler-A8DDB5?style=for-the-badge&logo=maptiler&logoColor=2B1D14">
<img src="https://img.shields.io/badge/CameraX-8FD3CE?style=for-the-badge&logo=android&logoColor=2B1D14">
<img src="https://img.shields.io/badge/WorkManager-F4A98E?style=for-the-badge&logo=android&logoColor=2B1D14">

</div>

<br/>

<h1>🐾 About AniMap</h1>

<div align="justify">

<strong>AniMap</strong> is a community-powered Android app that helps neighbors, pet owners, and volunteers spot, track, and rescue stray, missing, and injured animals. Instead of losing urgent updates in scattered social media threads, everything lives on one live map and feed.

Jump in as a <strong>Reporter</strong>, <strong>Volunteer</strong>, or <strong>Guest</strong>—snap and pin sightings even without cell signal, claim rescues so no two volunteers make the same trip, and alert helpers within 2 km when an animal is injured.

</div>

<br/>

<h1>🧡 Core Features</h1>

<div align="justify">

AniMap brings field sighting documentation, offline resilience, live mapping, and volunteer task coordination into one lightweight mobile app.

<details>
  <summary> 🪪 Role-Based Access & Guest Reporting </summary>
<p>

Accounts are managed via Firebase Authentication so sightings, task claims, and rescue outcomes are tied to verified community members.

- **`Reporter Mode`** – Focused on spotting stray, missing, or injured animals, tracking submitted cases, and monitoring rescue outcomes.
- **`Volunteer Mode`** – Designed for active responders claiming open cases, navigating to pinned locations, and logging field outcomes.
- **`Guest Mode (Report Only)`** – Allows urgent bystanders to submit animal sightings quickly without creating an account first.
- **`Role Switching & Password Recovery`** – Users can switch between Reporter and Volunteer perspectives or request password resets directly from the sign-in screen.
</p>
</details>

<details>
  <summary> 📷 4-Step Sighting Wizard & Image Compression </summary>
<p>

A guided, outdoor-friendly reporting flow lets users document an animal sighting in seconds:

- **`Species & Condition Assessment`** – Categorize animals (**Cat**, **Dog**, **Bird**, or **Other**) with condition tags (**Injured**, **Healthy**, **Missing**) and urgency levels (**Critical**, **High**, **Normal**).
- **`Client-Side Photo Compression (≤ 500 KB)`** – Captured CameraX or gallery images are automatically compressed to at most `500 KB` as `.jpg` files so uploads succeed reliably over 4G LTE connections.
- **`Species Placeholder Fallbacks`** – Reports submitted without a photo (or when camera access is declined) automatically display species-specific placeholder illustrations and severity-tinted icons.
- **`Identity Controls`** – Reporters can toggle whether their first name is shared with the responding volunteer.
</p>
</details>

<details>
  <summary> 📴 Offline File Outbox & WorkManager Sync </summary>
<p>

Engineered for neighborhood streets and dead zones where cellular connectivity drops unexpectedly:

- **`Local File Outbox (filesDir/outbox)`** – Sightings are saved locally as lightweight drafts paired with compressed photos, preventing lost reports when offline.
- **`Automatic Background Sync`** – Android `WorkManager` monitors network availability and automatically uploads queued photos and reports once Wi-Fi or mobile data returns.
- **`Live Sync Indicator & Manual Trigger`** – The Profile screen displays real-time queue status (*All reports synced* or pending count) alongside a manual **SYNC** button.
</p>
</details>

<details>
  <summary> 📍 Live OpenStreetMap & External Navigation Handoff </summary>
<p>

AniMap pairs lightweight in-app map browsing with reliable turn-by-turn routing:

- **`OpenStreetMap (osmdroid) + MapTiler`** – Renders clustered, color-coded sighting pins within selectable **1 km** or **2 km** proximity zones with search and condition/status filters.
- **`External Navigation Handoff`** – Tapping **Navigate** launches your phone's external maps app directly to the pinned sighting coordinates for turn-by-turn directions.
</p>
</details>

<details>
  <summary> 🔒 Exclusive Rescue Claiming & Live Status </summary>
<p>

Prevents multiple volunteers from making wasted, duplicate trips to the same animal:

- **`Atomic Task Locking`** – Only one volunteer can claim an `Unclaimed` report at a time, immediately locking it for other users.
- **`My Tasks Dashboard`** – Organizes a user's **Active** claims, **Completed** rescues, and submitted **Reports** with a visual progress timeline (*Reported* → *Claimed* → *Rescued / Treated / Fed*).
- **`Real-Time Feed Propagation`** – Status updates reflect immediately on the Nearby Reports feed and notify the original reporter.
</p>
</details>

<details>
  <summary> 🚨 2 km Proximity Alerts </summary>
<p>

Helps critical injury reports reach nearby volunteers quickly:

- **`2 km Radius Detection`** – Identifies registered volunteers within a **2 km radius** of a *Critical / Injured* sighting.
- **`In-App Notification Center`** – Delivers critical alerts, claim updates, and rescue outcomes straight to the app's bell feed.
</p>
</details>

<details>
  <summary> 🛡️ Location Privacy & Data Protection </summary>
<p>

Built-in privacy controls protect both animals and community members:

- **`Approximate vs. Exact Coordinates`** – Public feeds display approximate areas, while exact GPS coordinates and location notes are restricted to the reporter and assigned volunteer.
- **`Tamper-Resistant Claims`** – Enforces verified accounts, validates report fields, protects active task locks, and prevents unauthorized report deletion.
</p>
</details>

</div>

<br/>

<h1>🧭 How It Works</h1>

From spotting an animal to completing a rescue—here is how AniMap works in six simple steps:

<table width="100%">
  <tr>
    <td width="50%" valign="top">
      <p><strong>🐾 Step 1</strong></p>
      <h3>Choose Role or Guest Mode</h3>
      <p><code>Reporter</code> · <code>Volunteer</code> · <code>Guest Mode</code></p>
      <ul>
        <li>Open <strong>AniMap</strong> to sign in or register as a <strong>Reporter</strong> or <strong>Volunteer</strong>.</li>
        <li>Need to report fast? Tap <strong>Continue as Guest (Report Only)</strong> with zero setup.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><strong>📋 Step 2</strong></p>
      <h3>Browse Nearby Reports</h3>
      <p><code>2 km Feed</code> · <code>Urgency Badges</code> · <code>Quick Filters</code></p>
      <ul>
        <li>Land on the live <strong>Nearby Reports</strong> feed showing sightings within <strong>2 km</strong> with distance and status pills.</li>
        <li>Filter by <code>All</code>, <code>Critical</code>, <code>Unclaimed</code>, <code>< 1 km</code>, or <code>Yours</code>.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <p><strong>🗺️ Step 3</strong></p>
      <h3>Inspect the Sighting Map</h3>
      <p><code>OpenStreetMap</code> · <code>1 km / 2 km Rings</code> · <code>Pin Preview</code></p>
      <ul>
        <li>Switch to the <strong>Map</strong> tab to explore clustered, color-coded pins around your area.</li>
        <li>Toggle <strong>1 km</strong> or <strong>2 km</strong> radius rings and tap any pin to preview details.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><strong>📸 Step 4</strong></p>
      <h3>Log a Sighting in 4 Steps</h3>
      <p><code>Photo</code> → <code>Location</code> → <code>Condition</code> → <code>Submit</code></p>
      <ul>
        <li>Tap <strong><code>+</code> Report</strong> to snap a photo (or use fallback art), confirm the GPS pin, and pick species and condition.</li>
        <li>Submits live when online—or saves locally in Airplane Mode and auto-syncs once reconnected.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <p><strong>🚑 Step 5</strong></p>
      <h3>Claim & Complete Rescues</h3>
      <p><code>Exclusive Lock</code> · <code>Directions</code> · <code>Rescued / Treated / Fed</code></p>
      <ul>
        <li>Volunteers tap <strong>Claim Task</strong> to lock an open sighting exclusively and prevent duplicate trips.</li>
        <li>Tap <strong>Navigate</strong> for turn-by-turn directions, then log the final outcome once helped.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><strong>🔔 Step 6</strong></p>
      <h3>Track Alerts & Sync Status</h3>
      <p><code>Bell Alerts</code> · <code>Stats</code> · <code>Manual SYNC</code></p>
      <ul>
        <li>Tap the <strong>bell icon</strong> on Home for 2 km critical injury alerts and live updates on your reports.</li>
        <li>Open <strong>Profile</strong> to view your <strong>Reports</strong>, <strong>Rescues</strong>, and <strong>Active</strong> stats or trigger manual sync.</li>
      </ul>
    </td>
  </tr>
</table>

<br/>

<h1>📱 App Walkthrough</h1>

<div align="justify">

A quick tour of AniMap's six core screens and what you can do on each one:

<table width="100%">
  <tr>
    <th align="center" width="6%">#</th>
    <th align="left" width="24%">Screen</th>
    <th align="left" width="70%">Overview</th>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>1</strong></td>
    <td valign="top"><strong>🔐 Sign Up, Log In & Guest Entry</strong></td>
    <td valign="top">
      <p><code>Reporter</code> · <code>Volunteer</code> · <code>Guest Mode</code></p>
      <ul>
        <li>Switch between <strong>Sign up</strong> and <strong>Log in</strong> with instant inline field validation.</li>
        <li>Pick your primary role anytime or tap <strong>Continue as Guest (Report Only)</strong> during emergencies.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>2</strong></td>
    <td valign="top"><strong>🏠 Home — Nearby Reports Feed</strong></td>
    <td valign="top">
      <p><code>All</code> · <code>Critical</code> · <code>Unclaimed</code> · <code>< 1 km</code> · <code>Yours</code></p>
      <ul>
        <li>Live scrollable list of local sightings within <strong>2 km</strong> with species, distance, and urgency pills.</li>
        <li>Pull down to refresh or tap the top-right <strong>bell icon</strong> to check alerts.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>3</strong></td>
    <td valign="top"><strong>🗺️ Interactive Sighting Map</strong></td>
    <td valign="top">
      <p><code>1 km Zone</code> · <code>2 km Zone</code> · <code>Clustered Pins</code></p>
      <ul>
        <li>Explore nearby sightings on OpenStreetMap with color-coded urgency pins and search filters.</li>
        <li>Tap any pin or cluster to preview case details in a bottom sheet.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>4</strong></td>
    <td valign="top"><strong>➕ Guided 4-Step Report Wizard</strong></td>
    <td valign="top">
      <p><code>Photo</code> → <code>Location</code> → <code>Condition</code> → <code>Submit</code></p>
      <ul>
        <li>Auto-compresses photos to <strong>≤ 500 KB</strong> and displays species artwork if skipped.</li>
        <li>Shows instant <strong>Report sent!</strong> confirmation online—or <strong>Saved. Will sync.</strong> when offline.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>5</strong></td>
    <td valign="top"><strong>📋 My Tasks & Rescue Tracker</strong></td>
    <td valign="top">
      <p><code>Active</code> · <code>Completed</code> · <code>Reports</code></p>
      <ul>
        <li>Volunteers lock open cases exclusively, launch directions, and mark outcomes (<strong>Rescued</strong>, <strong>Treated</strong>, or <strong>Fed</strong>).</li>
        <li>Reporters follow live status progress from submission to resolution.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>6</strong></td>
    <td valign="top"><strong>👤 Profile & Offline Sync Hub</strong></td>
    <td valign="top">
      <p><code>2 KM ZONE</code> · <code>All reports synced</code> · <code>SYNC</code></p>
      <ul>
        <li>Displays your <strong>Reports</strong>, <strong>Rescues</strong>, and <strong>Active</strong> counters alongside your role badge.</li>
        <li>Tracks local outbox queue health with a one-tap manual <strong>SYNC</strong> button.</li>
      </ul>
    </td>
  </tr>
</table>

</div>

<br/>

<h1>⚙️ Setup & Installation</h1>

<div align="justify">

Follow these steps to build **AniMap** from source in **Android Studio** or install it directly onto an Android phone:

<table width="100%">
  <tr>
    <th align="center" width="6%">#</th>
    <th align="left" width="24%">Step</th>
    <th align="left" width="70%">Instructions</th>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>1</strong></td>
    <td valign="top"><strong>📥 Clone Repository</strong></td>
    <td valign="top">
      Clone the project to your local machine:
      <pre><code>git clone https://github.com/st-f4tima/AniMap.git
cd AniMap</code></pre>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>2</strong></td>
    <td valign="top"><strong>🔑 Add Config Files</strong></td>
    <td valign="top">
      API keys and Firebase credentials are gitignored. Request both files directly from the developers and place them as shown:
      <ul>
        <li><strong><code>local.properties</code></strong> → project root (<code>sdk.dir</code>, <code>MAPTILER_KEY</code>, <code>CONTACT_EMAIL</code>, <code>SUPABASE_URL</code>, <code>SUPABASE_ANON_KEY</code>)</li>
        <li><strong><code>google-services.json</code></strong> → inside <code>app/</code></li>
      </ul>
      <pre><code>AniMap/
├── local.properties
└── app/
    └── google-services.json</code></pre>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>3</strong></td>
    <td valign="top"><strong>🔄 Sync Gradle</strong></td>
    <td valign="top">
      Open the cloned <strong>AniMap</strong> folder in <strong>Android Studio</strong>, click <strong>Sync Project with Gradle Files</strong>, and wait for dependencies to finish downloading.
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>4</strong></td>
    <td valign="top"><strong>📱 Build & Install</strong></td>
    <td valign="top">
      <ul>
        <li><strong>USB Run (Recommended):</strong> Enable <em>Developer Options</em> and <em>USB Debugging</em> on your Android phone (Android 7.0+), connect via USB, and click <strong>Run ▶️</strong> (or run <code>./gradlew installDebug</code>).</li>
        <li><strong>Standalone APK:</strong> Go to <strong>Build → Generate Bundle(s) / APK(s) → Generate APK(s)</strong> (or run <code>./gradlew assembleDebug</code>), then copy <code>app/build/outputs/apk/debug/app-debug.apk</code> to your phone and allow <em>Install unknown apps</em>.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td align="center" valign="top"><strong>5</strong></td>
    <td valign="top"><strong>🐾 Permissions & Test</strong></td>
    <td valign="top">
      Launch <strong>AniMap</strong>, grant <strong>Location</strong> and <strong>Camera</strong> permissions, and sign in as a <strong>Reporter</strong>, <strong>Volunteer</strong>, or <strong>Guest</strong>. Submit a sighting online—or toggle <strong>Airplane Mode</strong> to test local queuing and automatic sync once reconnected.
    </td>
  </tr>
</table>

> **Notes:** Without `local.properties` and `app/google-services.json`, Gradle will compile with empty API keys and cloud services will not connect. Denying Camera permission falls back to gallery selection or species placeholder art; denying Location permission falls back to manual map pinning.

</div>

<br/>

<h1>📲 Device Requirements</h1>

<table width="100%">
  <tr>
    <th align="left" width="30%">Requirement</th>
    <th align="left" width="35%">Minimum</th>
    <th align="left" width="35%">Recommended</th>
  </tr>
  <tr>
    <td><strong>🤖 Android OS</strong></td>
    <td>Android 7.0 Nougat (API 24)</td>
    <td>Android 13 – 17 (Targeted up to API 37)</td>
  </tr>
  <tr>
    <td><strong>⚡ Processor</strong></td>
    <td>Quad-core 1.8 GHz</td>
    <td>Octa-core 2.2 GHz+</td>
  </tr>
  <tr>
    <td><strong>💾 RAM</strong></td>
    <td>3 GB</td>
    <td>6 GB+</td>
  </tr>
  <tr>
    <td><strong>📂 Storage</strong></td>
    <td>150 MB free space (APK + offline queue)</td>
    <td>500 MB+ free space</td>
  </tr>
  <tr>
    <td><strong>📡 Hardware & Network</strong></td>
    <td>GPS / Location Services & Rear Camera</td>
    <td>High-Accuracy GPS, CameraX camera, 4G LTE / Wi-Fi</td>
  </tr>
</table>

<br/>

<h1>🔭 Roadmap & Future Work</h1>

<div align="justify">

To expand AniMap from a validated community prototype into a full-scale animal rescue network, the following enhancements are planned:

<ul>
  <li>
  <strong>📲 Automated Background FCM Push Delivery:</strong> Deploy a Firebase Cloud Function triggered by new Firestore <code>pushOutbox</code> documents so volunteers within 1–2 km receive native Android system-tray notifications even when the app is closed.
  </li>

  <li>
  <strong>💬 In-App Volunteer & Reporter Messaging:</strong> Add lightweight, per-report status comments so responding volunteers can ask spotters quick follow-up questions without leaving the app.
  </li>

  <li>
  <strong>🏥 Local Veterinary Clinic & Animal Shelter Directory:</strong> Integrate nearby partner veterinary clinics, rescue groups, and shelters onto the map with emergency contact shortcuts for critical injury cases.
  </li>
</ul>

</div>

<br/>

<h1>🤓 Stuff for Nerds</h1>

<div align="justify">

<p>
Curious about what happens under the hood? AniMap is a single-module Android app (<code>app</code>) built with <strong>Kotlin 2.4.0</strong>, <strong>Jetpack Compose</strong>, and <strong>Gradle</strong> using an <strong>MVVM</strong> + offline-outbox architecture.
</p>

<details>
  <summary> 🔄 How Data Flows (From Phone to Cloud & Back) </summary>
<p>

Instead of uploading directly over shaky mobile data and risking lost reports, AniMap uses a <strong>4-stage store-and-forward pipeline</strong>:

1. **Capture & Shrink:** CameraX captures the animal photo and compresses it on-device to **≤ 500 KB** (`.jpg`), while Fused Location reads the GPS coordinates.
2. **Save Locally First:** Even if you have full signal—or zero signal in Airplane Mode—AniMap saves the report details as a `.json` draft alongside the `.jpg` inside the phone's private `filesDir/outbox` folder.
3. **Background Auto-Sync:** Android `WorkManager` watches network status via `ConnectivityManager`. As soon as Wi-Fi or 4G/5G is available, it uploads the heavy photo to **Supabase Storage** and saves the lightweight text record + photo link to **Cloud Firestore**.
4. **Live Map & 2 km Alerts:** Firestore immediately pushes the new pin to everyone's **Nearby Reports** feed and **OpenStreetMap** (`osmdroid`) view. If the animal is marked *Critical / Injured*, a Haversine distance check finds volunteers within **2 km** and creates alert entries in `notifications` and `pushOutbox`.

```mermaid
flowchart LR
  A["📱 Compose UI & ViewModel<br/>(Photo + GPS + Details)"] --> B["🗜️ Image Compressor<br/>(JPEG ≤ 500 KB)"]
  B --> C["📂 Local File Outbox<br/>(filesDir/outbox: .json + .jpg)"]
  C --> D{"⚙️ WorkManager<br/>(Online Check)"}
  D -- "Offline" --> C
  D -- "Online (HTTPS)" --> E["🪣 Supabase Storage<br/>(report-photos bucket)"]
  D -- "Online (HTTPS)" --> F["🔥 Cloud Firestore<br/>(reports, tasks, notifications)"]
  F --> G["🗺️ Live Feed, osmdroid Map<br/>& 2 km Volunteer Alerts"]
```
</p>
</details>

<details>
  <summary> 🗄️ How Cloud Data Is Organized (Firestore & Supabase) </summary>
<p>

AniMap splits data across two cloud services so mobile data stays fast and cheap:

- **Supabase Storage (`report-photos/`):** Stores only the compressed `.jpg` animal photos and returns a public URL. Keeping binary images out of Firestore keeps map and feed loading snappy.
- **Cloud Firestore (`reports/`):** Stores each sighting's species, condition, urgency, status (`REPORTED` → `CLAIMED` → `RESCUED` / `TREATED`), photo URL, and **approximate coordinates** for public map pins.
  - **`reports/{id}/private/details`:** A locked sub-document holding the **exact GPS coordinates** and sensitive notes, readable only by the reporter and the volunteer who claimed the rescue.
  - **`reports/{id}/history/`:** An audit log tracking when a report was created, claimed, and resolved.
- **Cloud Firestore (`users/`):** Stores each user's active role (`Reporter` or `Volunteer`), display name, last known area, and **2 km alert radius** preference.
- **Cloud Firestore (`notifications/` & `pushOutbox/`):** Powers the in-app bell notification feed and queues critical alert payloads for Firebase Cloud Messaging (FCM).
</p>
</details>

<details>
  <summary> 🧰 Full Tech Stack & Library Versions </summary>
<p>

<table width="100%">
  <tr>
    <th align="left" width="40%">Layer / Tool</th>
    <th align="left" width="60%">Specification</th>
  </tr>
  <tr>
    <td><strong>IDE & Build System</strong></td>
    <td>Android Studio • Gradle (AGP <code>9.4.1</code>) • Java 11</td>
  </tr>
  <tr>
    <td><strong>Language & Architecture</strong></td>
    <td>Kotlin <code>2.4.0</code> • MVVM (ViewModel + StateFlow)</td>
  </tr>
  <tr>
    <td><strong>UI Framework</strong></td>
    <td>Jetpack Compose (BOM <code>2026.02.01</code>) • Material 3 • Lifecycle <code>2.11.0</code></td>
  </tr>
  <tr>
    <td><strong>Android SDK</strong></td>
    <td>Min SDK <code>24</code> (Android 7.0) • Compile & Target SDK <code>37</code></td>
  </tr>
  <tr>
    <td><strong>Backend & Security</strong></td>
    <td>Firebase BOM <code>35.2.0</code> (Auth, Cloud Firestore, Messaging, Analytics) + Firestore Security Rules v2</td>
  </tr>
  <tr>
    <td><strong>Media Storage</strong></td>
    <td>Supabase Storage (<code>storage-kt 3.1.1</code> + <code>ktor-client-android 3.0.3</code>)</td>
  </tr>
  <tr>
    <td><strong>Maps & Location</strong></td>
    <td><code>osmdroid 6.1.20</code> • MapTiler • Google Play Services Location <code>21.3.0</code> • External Maps Intent</td>
  </tr>
  <tr>
    <td><strong>Camera & Offline Sync</strong></td>
    <td>CameraX <code>1.3.4</code> • Android WorkManager <code>2.10.0</code> • Local JSON/JPEG Outbox</td>
  </tr>
</table>
</p>
</details>

<details>
  <summary> 📁 Project Directory Structure </summary>

```text
AniMap/
├── 📁 app/
│   ├── 📁 src/main/
│   │   ├── 📁 java/com/example/animap/
│   │   │   ├── 📁 data/
│   │   │   │   ├── 📁 outbox/          # Offline JSON/JPG outbox & WorkManager sync worker
│   │   │   │   ├── 📁 repository/      # Firestore & Supabase Storage repositories
│   │   │   │   └── 📁 model/           # SightingReport, UserProfile, Notification models
│   │   │   │
│   │   │   ├── 📁 ui/
│   │   │   │   ├── 📁 auth/            # Sign In, Sign Up, Guest Mode & validation
│   │   │   │   ├── 📁 home/            # Nearby Reports feed & filter chips
│   │   │   │   ├── 📁 map/             # OpenStreetMap (osmdroid) & radius overlays
│   │   │   │   ├── 📁 report/flow/     # 4-step ReportFlow, ReviewStep & ReportSavedScreen
│   │   │   │   ├── 📁 tasks/           # My Tasks (Active, Completed, Reports) & claiming
│   │   │   │   ├── 📁 notifications/   # Proximity alert & status update feed
│   │   │   │   ├── 📁 profile/         # Role-based ProfileScreen & sync status card
│   │   │   │   └── 📁 theme/           # Color.kt, Theme.kt & Type.kt (Winky Sans / Nunito)
│   │   │   │
│   │   │   └── MainActivity.kt         # App entry point & edge-to-edge navigation shell
│   │   │
│   │   ├── 📁 res/                     # Drawables, custom fonts, mipmap icons & values
│   │   └── 📄 AndroidManifest.xml
│   │
│   ├── 📄 build.gradle.kts
│   └── 📄 google-services.json         # (Gitignored — request from developers)
│
├── 📁 gradle/
│   └── libs.versions.toml
├── 📄 firestore.rules                  # Server-side Firestore security & claim rules
├── 📄 build.gradle.kts
├── 📄 settings.gradle.kts
├── 📄 local.properties                 # (Gitignored — API keys & SDK paths)
└── 📄 README.md
```
</details>

</div>

<br/>

<h1 align="center">ᴅᴇᴠᴇʟᴏᴘᴇʀs</h1>

<div align="center">
  <table>
    <tr>
      <td align="center" width="175">
        <a href="https://github.com/carissseee">
          <img src="https://github.com/carissseee.png?size=250" width="125" height="125" alt="carissseee" />
          <br />
          <img src="https://img.shields.io/badge/%C2%A0%C2%A0%C2%A0carissseee%C2%A0%C2%A0%C2%A0-8FD3CE?style=for-the-badge&logo=github&logoColor=2B1D14" alt="carissseee" />
        </a>
      </td>
      <td align="center" width="175">
        <a href="https://github.com/ennage">
          <img src="https://github.com/ennage.png?size=250" width="125" height="125" alt="ennage" />
          <br />
          <img src="https://img.shields.io/badge/%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0ennage%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0-C2E5A0?style=for-the-badge&logo=github&logoColor=2B1D14" alt="ennage" />
        </a>
      </td>
      <td align="center" width="175">
        <a href="https://github.com/st-f4tima">
          <img src="https://github.com/st-f4tima.png?size=250" width="125" height="125" alt="st-f4tima" />
          <br />
          <img src="https://img.shields.io/badge/%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0st--f4tima%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0%C2%A0-F6D98E?style=for-the-badge&logo=github&logoColor=2B1D14" alt="st-f4tima" />
        </a>
      </td>
    </tr>
  </table>
</div>