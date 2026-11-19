# ViWeed: Play Console forms (draft answers)

Answers checked against the app on 2026-11-17 (merged manifest: no INTERNET permission). Recheck if the app gains
network access, accounts, ads or analytics.

## 1. Data safety (App content > Data safety)

| Question | Answer | Why |
| --- | --- | --- |
| Does your app collect or share any of the required user data types? | **No** | Play counts data as collected only when it leaves the device. ViWeed has no internet permission; location, videos and results stay on the phone. |
| Is all user data encrypted in transit? | Not asked (no data collected) | |
| Do you provide a way for users to request that their data is deleted? | Users delete videos and results in the app; uninstalling removes everything | |

Note: sharing a video with another app happens only when the user taps Share; Play does not count user-chosen sharing
as the developer sharing data.

## 2. Foreground service (App content > Foreground service permissions)

ViWeed declares two types for the same task; Android 15 and later use media processing, older versions data sync.

**Task description (both types)**
> When the user taps Start detection, ViWeed analyses the row video they chose on the device: it reads the frames,
> finds and counts weeds, and writes a marked copy of the video. This takes several minutes. The service shows a
> progress notification with a Stop button and ends when the analysis is done or stopped.

**Impact if the task is deferred or interrupted**
> The user waits in the field with the screen on, or loses the analysis if they lock the phone or switch apps, and
> must start again.

**Video**: a short screen recording showing:
1. Start detection.
2. Lock the phone.
3. The progress notification.
4. The "Detection finished" notice.

Upload it as an unlisted YouTube video and paste the link.

## 3. Permissions shown to users

| Permission | Purpose |
| --- | --- |
| Precise and approximate location | Saves where each row video was recorded |
| Read videos | Finds the video just recorded with the camera app, or one picked for import |
| Notifications | "Return to ViWeed" after recording; detection progress and finished notices |
| Foreground service, wake lock | Keeps detection running with the screen off |

`ACCESS_NETWORK_STATE` and `RECEIVE_BOOT_COMPLETED` come from libraries pulled in by the LiteRT model runtime (Play
asset delivery and WorkManager). The app itself does not use them, and without the INTERNET permission no data can
leave the phone.

## 4. Content rating (questionnaire)

- Category: Utility, productivity, communication or other.
- Violence, sexual content, profanity, controlled substances, gambling: **No** to all.
- Users interact or share content with each other: **No**.
- Shares user location with other users: **No**.
- Herbicides are named as label references only; no drug, alcohol or tobacco content.

## 5. Target audience and other declarations

- Target age: **18 and over** (vineyard operators). Not designed for children.
- Ads: **No ads**.
- In-app purchases: **None**.
- News app: **No**. Government app: **No**. Health app: **No**. Financial features: **None**.
- App access: **All features are available without login**.

## 6. Closed test before production

Play requires a closed test with at least 12 testers for 14 days before a new personal developer account can publish
to production. Collect testers' Google account emails in advance.
