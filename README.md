<div align="center">

  <img width="100%" alt="AniMap — Reporters & Volunteers for Animals in Need" src="assets/banner.gif" />

  <br/>

  <h3>SPOT &nbsp;›&nbsp; PIN &nbsp;›&nbsp; CLAIM &nbsp;›&nbsp; RESCUE</h3>

  <p>
    An <strong>offline-first Android app</strong> connecting everyday bystanders with nearby volunteers<br/>
    to spot, claim, and rescue stray, missing, and injured animals.
  </p>

  <!-- Soft Ice-Sky Stack Pills (Banner-Matched) -->
  <p>
    <img src="https://img.shields.io/badge/Kotlin_2.4.0-EAF5FF?style=for-the-badge&logo=kotlin&logoColor=2478D1" alt="Kotlin 2.4.0" />
    <img src="https://img.shields.io/badge/Jetpack_Compose-EAF5FF?style=for-the-badge&logo=jetpackcompose&logoColor=D96B27" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Firebase-EAF5FF?style=for-the-badge&logo=firebase&logoColor=D48817" alt="Firebase" />
    <img src="https://img.shields.io/badge/Supabase-EAF5FF?style=for-the-badge&logo=supabase&logoColor=259E70" alt="Supabase" />
    <img src="https://img.shields.io/badge/OpenStreetMap-EAF5FF?style=for-the-badge&logo=openstreetmap&logoColor=2478D1" alt="OpenStreetMap" />
  </p>

  <!-- Primary CTA Buttons (Bluebird Blue & Tabby Orange) -->
  <p>
    <a href="#-getting-started">
      <img src="https://img.shields.io/badge/Get_Started-2478D1?style=for-the-badge&logo=android&logoColor=white" alt="Get Started" />
    </a>
    <a href="#-how-it-works">
      <img src="https://img.shields.io/badge/How_It_Works-D96B27?style=for-the-badge" alt="How It Works" />
    </a>
  </p>

  <br/>

  <!-- Quick Navigation -->
  <p>
    <sub>
      <a href="#-why-animap">Why AniMap</a> &nbsp;·&nbsp;
      <a href="#-how-it-works">How It Works</a> &nbsp;·&nbsp;
      <a href="#-screenshots">Screenshots</a> &nbsp;·&nbsp;
      <a href="#-features">Features</a> &nbsp;·&nbsp;
      <a href="#-un-sustainable-development-goals">SDGs</a> &nbsp;·&nbsp;
      <a href="#-architecture--stack">Architecture</a> &nbsp;·&nbsp;
      <a href="#-getting-started">Setup</a> &nbsp;·&nbsp;
      <a href="#-roadmap">Roadmap</a> &nbsp;·&nbsp;
      <a href="#-developers">Team</a>
    </sub>
  </p>

</div>
<br/>

<h3 align="center" id="-why-animap">✦ ⋆ ˚｡ 🐾 𝐖𝐇𝐘 𝐀𝐍𝐈𝐌𝐀𝐏 🐾 ˚｡ ⋆ ✦</h3>

> *One sighting. One claim. One rescue.*

Social media rescue threads are scattered, slow, and easy to miss—especially when you have no cell signal. **AniMap** replaces them with a single live map and neighborhood feed so bystanders and volunteers can act fast without duplicating effort.

- **Report without signal** — capture and compress photos offline; WorkManager syncs automatically when connectivity returns.
- **Zero duplicate trips** — atomic task locking ensures only one volunteer claims an open rescue at a time.
- **2 km critical alerts** — nearby volunteers are flagged immediately when an animal is marked *Critical / Injured*.

<br/>

<h3 align="center" id="-how-it-works">✦ ⋆ ˚｡ 🗺️ 𝐇𝐎𝐖 𝐈𝐓 𝐖𝐎𝐑𝐊𝐒 🗺️ ˚｡ ⋆ ✦</h3>
<p align="center"><sub>From a sighting on the street to a verified rescue in six steps.</sub></p>

<table width="100%">
  <tr>
    <td width="50%" valign="top">
      <h4>🪪 1. Sign In or Go Guest</h4>
      <sub><code>Reporter</code> · <code>Volunteer</code> · <code>Guest Mode</code></sub>
      <p>Register or log in, switch roles anytime, or tap <strong>Continue as Guest</strong> for immediate emergency reporting.</p>
    </td>
    <td width="50%" valign="top">
      <h4>🔔 2. Browse Nearby Reports</h4>
      <sub><code>2 km Feed</code> · <code>Critical</code> · <code>Unclaimed</code> · <code>&lt; 1 km</code></sub>
      <p>View live sightings within 2 km with species, distance, and urgency pills, plus a bell feed for proximity alerts.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h4>📍 3. Explore the Sighting Map</h4>
      <sub><code>OpenStreetMap</code> · <code>1 km / 2 km Rings</code></sub>
      <p>Inspect clustered, color-coded pins on OpenStreetMap, toggle radius rings, and tap any pin for a bottom-sheet preview.</p>
    </td>
    <td width="50%" valign="top">
      <h4>📸 4. Report in 4 Steps</h4>
      <sub><code>Photo</code> → <code>Location</code> → <code>Condition</code> → <code>Submit</code></sub>
      <p>Auto-compresses photos to ≤ 500 KB (or uses species fallback art). Sends immediately online or queues in the offline outbox.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h4>🐾 5. Claim &amp; Resolve Rescues</h4>
      <sub><code>Active</code> · <code>Completed</code> · <code>Reports</code></sub>
      <p>Volunteers lock open cases exclusively, launch external turn-by-turn directions, and log outcomes (<strong>Rescued</strong>, <strong>Treated</strong>, or <strong>Fed</strong>).</p>
    </td>
    <td width="50%" valign="top">
      <h4>📊 6. Track Stats &amp; Outbox Health</h4>
      <sub><code>2 KM ZONE</code> · <code>All reports synced</code> · <code>SYNC</code></sub>
      <p>Monitor <strong>Reports</strong>, <strong>Rescues</strong>, and <strong>Active</strong> counters on Profile and trigger manual sync whenever needed.</p>
    </td>
  </tr>
</table>

<br/>

<h3 align="center" id="-screenshots">✦ ⋆ ˚｡ 📱 𝐒𝐂𝐑𝐄𝐄𝐍𝐒𝐇𝐎𝐓𝐒 📱 ˚｡ ⋆ ✦</h3>
<p align="center"><sub>A quick look inside AniMap's core screens.</sub></p>

<div align="center">
  <table width="100%">
    <tr>
      <td align="center" width="33%" valign="top">
        <img src="assets/Home.png" width="210" alt="Nearby Reports Feed" />
        <br/><br/>
        <strong>Nearby Reports</strong><br/>
        <sub>2 km live feed with species &amp; urgency pills.</sub>
      </td>
      <td align="center" width="33%" valign="top">
        <img src="assets/Map.jpg" width="210" alt="Live Sighting Map" />
        <br/><br/>
        <strong>Sighting Map</strong><br/>
        <sub>Clustered OpenStreetMap pins &amp; radius rings.</sub>
      </td>
      <td align="center" width="33%" valign="top">
        <img src="assets/Details.png" width="210" alt="Sighting Details" />
        <br/><br/>
        <strong>Report Details</strong><br/>
        <sub>Full case info, status timeline &amp; navigation.</sub>
      </td>
    </tr>
  </table>

  <table>
    <tr>
      <td align="center" width="260" valign="top">
        <img src="assets/MyTasks.png" width="210" alt="My Tasks" />
        <br/><br/>
        <strong>My Tasks</strong><br/>
        <sub>Active claims, completed rescues &amp; reports.</sub>
      </td>
      <td align="center" width="260" valign="top">
        <img src="assets/Profile.jpg" width="210" alt="Profile & Outbox Sync" />
        <br/><br/>
        <strong>Profile &amp; Sync</strong><br/>
        <sub>Role switching, stats &amp; offline outbox status.</sub>
      </td>
    </tr>
  </table>
</div>

<br/>

<h3 align="center" id="-features">✦ ⋆ ˚｡ 🧡 𝐑𝐎𝐋𝐄𝐒 &amp; 𝐂𝐎𝐑𝐄 𝐅𝐄𝐀𝐓𝐔𝐑𝐄𝐒 🧡 ˚｡ ⋆ ✦</h3>
<p align="center"><sub>Built for dead zones, fast triage, and privacy-first coordination.</sub></p>

| | Feature | What It Does |
| :-: | :--- | :--- |
| 🪪 | **Role-Based Access & Guest Mode** | Switch between **Reporter** and **Volunteer** via Firebase Auth, or use **Guest Mode (Report Only)** during emergencies with no sign-up required. |
| 📸 | **4-Step Sighting Wizard** | Tag species (*Cat, Dog, Bird, Other*), condition (*Injured, Healthy, Missing*), and urgency (*Critical, High, Normal*). Photos auto-compress to **≤ 500 KB** `.jpg` via CameraX. |
| 📴 | **Offline Outbox & Auto-Sync** | Drafts and compressed photos save locally in `filesDir/outbox` when offline and upload automatically via **WorkManager** once connectivity returns. |
| 🗺️ | **Live OpenStreetMap & Handoff** | Clustered, color-coded pins inside selectable **1 km / 2 km** zones using `osmdroid` + MapTiler, with one-tap **Navigate** handoff to external maps. |
| 🔒 | **Exclusive Rescue Claiming** | Atomic task locking prevents duplicate trips and tracks each case from `Reported → Claimed → Rescued / Treated / Fed`. |
| 🚨 | **2 km Alerts & Location Privacy** | Flags volunteers within **2 km** of *Critical / Injured* sightings. Public feeds show approximate areas; exact GPS stays locked to the reporter and assigned volunteer. |

<br/>

<h3 align="center" id="-un-sustainable-development-goals">✦ ⋆ ˚｡ 🌍 𝐔𝐍 𝐒𝐔𝐒𝐓𝐀𝐈𝐍𝐀𝐁𝐋𝐄 𝐃𝐄𝐕𝐄𝐋𝐎𝐏𝐌𝐄𝐍𝐓 𝐆𝐎𝐀𝐋𝐒 🌍 ˚｡ ⋆ ✦</h3>
<p align="center"><sub>Turning neighborhood sightings into measurable community impact.</sub></p>

<table width="100%">
  <tr>
    <td align="center" width="34%" valign="top">
      <a href="https://sdgs.un.org/goals/goal15">
        <img src="https://sdgs.un.org/sites/default/files/goals/E_SDG_Icons-15.jpg" width="100" alt="SDG 15 — Life on Land" />
      </a>
      <br/><br/>
      <strong>SDG 15 · Life on Land</strong><br/>
      <sub>Protects stray and injured animals through faster documentation and verified rescues.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="https://sdgs.un.org/goals/goal11">
        <img src="https://sdgs.un.org/sites/default/files/goals/E_SDG_Icons-11.jpg" width="100" alt="SDG 11 — Sustainable Cities and Communities" />
      </a>
      <br/><br/>
      <strong>SDG 11 · Sustainable Cities</strong><br/>
      <sub>Coordinated local response lowers road hazards and builds humane neighborhood care.</sub>
    </td>
    <td align="center" width="33%" valign="top">
      <a href="https://sdgs.un.org/goals/goal3">
        <img src="https://sdgs.un.org/sites/default/files/goals/E_SDG_Icons-03.jpg" width="100" alt="SDG 3 — Good Health and Well-Being" />
      </a>
      <br/><br/>
      <strong>SDG 3 · Good Health &amp; Well-Being</strong><br/>
      <sub>Earlier tracking of sick or injured strays helps manage animal health and reduce zoonotic risks.</sub>
    </td>
  </tr>
</table>

<br/>

<h3 align="center" id="-architecture--stack">✦ ⋆ ˚｡ 🏗️ 𝐀𝐑𝐂𝐇𝐈𝐓𝐄𝐂𝐓𝐔𝐑𝐄 &amp; 𝐒𝐓𝐀𝐂𝐊 🏗️ ˚｡ ⋆ ✦</h3>
<p align="center"><sub>Single-module MVVM Android app with an offline-first store-and-forward pipeline.</sub></p>

```mermaid
flowchart LR
  A["📱 Compose UI & ViewModel<br/>(Photo + GPS + Details)"] --> B["🗜️ Image Compressor<br/>(JPEG ≤ 500 KB)"]
  B --> C["📂 Local File Outbox<br/>(filesDir/outbox)"]
  C --> D{"⚙️ WorkManager<br/>(Online Check)"}
  D -- "Offline" --> C
  D -- "Online" --> E["🪣 Supabase Storage<br/>(report-photos)"]
  D -- "Online" --> F["🔥 Cloud Firestore<br/>(reports, tasks, alerts)"]
  F --> G["🗺️ Live Feed & osmdroid Map<br/>(2 km Volunteer Alerts)"]
```

<table align="center" width="100%">
  <tr>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/kotlin/kotlin-original.svg" alt="Kotlin" width="50"/>
      <br/><b>Kotlin 2.4.0</b>
      <br/><sub>MVVM + StateFlow</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/jetpackcompose/jetpackcompose-original.svg" alt="Jetpack Compose" width="50"/>
      <br/><b>Jetpack Compose</b>
      <br/><sub>Material 3 UI</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/firebase/firebase-original.svg" alt="Firebase" width="50"/>
      <br/><b>Firebase</b>
      <br/><sub>Auth, Firestore &amp; Rules v2</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/supabase/supabase-original.svg" alt="Supabase" width="50"/>
      <br/><b>Supabase Storage</b>
      <br/><sub>Compressed photo hosting</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src="https://cdn.simpleicons.org/openstreetmap/7EBC6F" alt="OpenStreetMap" width="50"/>
      <br/><b>OpenStreetMap</b>
      <br/><sub>osmdroid + MapTiler</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/android/android-original.svg" alt="CameraX & WorkManager" width="50"/>
      <br/><b>CameraX &amp; WorkManager</b>
      <br/><sub>Offline outbox &amp; auto-sync</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/androidstudio/androidstudio-original.svg" alt="Android Studio" width="50"/>
      <br/><b>Android Studio</b>
      <br/><sub>Gradle · API 24–37</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://cdn.simpleicons.org/git/F05032" alt="Git" width="36"/>
      &nbsp;
      <img src="https://cdn.simpleicons.org/github/796078" alt="GitHub" width="36"/>
      <br/><b>Git + GitHub</b>
      <br/><sub>Version control</sub>
    </td>
  </tr>
</table>

<br/>

<h3 align="center" id="-getting-started">✦ ⋆ ˚｡ ⚙️ 𝐆𝐄𝐓𝐓𝐈𝐍𝐆 𝐒𝐓𝐀𝐑𝐓𝐄𝐃 ⚙️ ˚｡ ⋆ ✦</h3>

1. **Clone the repository**
   ```bash
   git clone https://github.com/st-f4tima/AniMap.git && cd AniMap
   ```
2. **Add gitignored credentials** *(request from the developers)*
   - `local.properties` in project root (`sdk.dir`, `MAPTILER_KEY`, `CONTACT_EMAIL`, `SUPABASE_URL`, `SUPABASE_ANON_KEY`)
   - `google-services.json` inside `app/`
3. **Sync & Run**
   - Open in **Android Studio**, click **Sync Project with Gradle Files**, and run on a physical device or emulator (`API 24+`).
   - Grant **Location** and **Camera** permissions; toggle **Airplane Mode** to test offline queuing and automatic sync on reconnect.

<br/>

<h3 align="center" id="-roadmap">✦ ⋆ ˚｡ 🔭 𝐑𝐎𝐀𝐃𝐌𝐀𝐏 🔭 ˚｡ ⋆ ✦</h3>
<p align="center"><sub>Where AniMap is today and what's coming next.</sub></p>

| Status | Milestone | Details |
| :---: | :--- | :--- |
| ✅ | **Offline-First Core** | 4-step sighting wizard, ≤ 500 KB CameraX compression, `filesDir/outbox` queue, and WorkManager auto-sync. |
| ✅ | **Live Map & Exclusive Claiming** | `osmdroid` + MapTiler 1–2 km proximity pins, atomic volunteer claiming, and 2 km critical injury alerts. |
| ✅  | **Automated FCM Push Delivery** | Cloud Function triggered by `pushOutbox` for native push alerts within 1–2 km even when the app is closed. |
| 🚧 | **In-App Case Messaging** | Per-report comment threads so volunteers can ask reporters quick follow-up questions on active cases. |
| 🔮 | **Vet Clinic & Shelter Directory** | Partner clinics and local rescue groups pinned directly on the map with emergency contact handoff. |
| 🔮 | **Impact Analytics & Heatmaps** | Neighborhood rescue trends and high-incident zone heatmaps to help local groups plan spay/neuter drives. |
| 🔮 | **Task Pointing System & Leaderboard** | Points awarded for verified sightings and completed rescues, with a community volunteer leaderboard to encourage active participation. |

<br/>

<h3 align="center" id="-developers">✦ ⋆ ˚｡ 🐾 𝐃𝐄𝐕𝐄𝐋𝐎𝐏𝐄𝐑𝐒 🐾 ˚｡ ⋆ ✦</h3>
<p align="center"><sub>Built by the team behind AniMap.</sub></p>

<div align="center">
  <table>
    <tr>
      <td align="center" width="200" valign="top">
        <a href="https://github.com/carissseee">
          <img src="https://github.com/carissseee.png?size=250" width="100" height="100" alt="carissseee" />
        </a>
        <br/><br/>
        <a href="https://github.com/carissseee">
          <img src="https://img.shields.io/badge/@carissseee-49B6FF?style=for-the-badge&logo=github&logoColor=white" alt="@carissseee" />
        </a>
      </td>
      <td align="center" width="200" valign="top">
        <a href="https://github.com/ennage">
          <img src="https://github.com/ennage.png?size=250" width="100" height="100" alt="ennage" />
        </a>
        <br/><br/>
        <a href="https://github.com/ennage">
          <img src="https://img.shields.io/badge/@ennage-7DD3B0?style=for-the-badge&logo=github&logoColor=1E293B" alt="@ennage" />
        </a>
      </td>
      <td align="center" width="200" valign="top">
        <a href="https://github.com/st-f4tima">
          <img src="https://github.com/st-f4tima.png?size=250" width="100" height="100" alt="st-f4tima" />
        </a>
        <br/><br/>
        <a href="https://github.com/st-f4tima">
          <img src="https://img.shields.io/badge/@st--f4tima-F8A563?style=for-the-badge&logo=github&logoColor=1E293B" alt="@st-f4tima" />
        </a>
      </td>
    </tr>
  </table>
</div>

<br/>

<p align="center">
  <sub><i>Made with 🧡 for every stray waiting to be found.</i></sub>
</p>
