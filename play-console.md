# YapScroll on Google Play: every answer the Console asks for

- **Package** `cc.yapcam.yapscroll`. App, free, with a subscription and one in-app product. Default language en-US.
- **Name** per language, `title` in `listing.json`: what people there search for ("Voice & Floating Teleprompter" in English); the app's own name is on its icon and in its text. Never YapCam: another developer's app has that name on Google Play.
- **Texts** in 82 languages: one file each in `listing/`, checked and joined into `listing.json` by `listing.py`. `updateNotes` are the notes of the newest release. Pictures: a language without its own shows the English ones.
- **Category** Video Players & Editors. **Tags** Video editor, Camera, Productivity (the closest the Console offers). **Email** hello@yapcam.cc. **Website** https://yapcam.cc/android. No phone number.
- **Privacy policy** https://yapcam.cc/legal/privacy#android-app.
- **Countries** all. **Ads** none. **App access** everything works without an account or a sign-in.
- **Target age** 18 and over. Not aimed at children.
- **Content rating** category Utility, Productivity, Communication or Other. No to every question (no user interaction, no sharing of location, no purchases of physical goods; digital purchase: yes, through Google Play).
- **News app** no. **Government app** no. **Financial features** none. **Health** none. **Advertising ID** not used.
- **Android 10 and later**, phones and tablets, 64 and 32 bit. A camera is not required to install it.
- **App signing** by Google Play; the bundle is signed with an upload key of the app's own.

## What it sells (all through Google Play Billing)

The app reads these ids; all three must be active before the first release is reviewed. Texts per language: `product` in `listing.json`. Tax category: digital app sales.

| Id | Kind | Price (US) |
| --- | --- | --- |
| `yapscroll_pro`, base plan `yearly` | auto-renewing, 1 year, grace period 7 days, account hold on | US$29.99 |
| `yapscroll_pro`, base plan `monthly` | auto-renewing, 1 month, grace period 7 days, account hold on | US$7.99 |
| `yapscroll_pro_lifetime` | one-time product, bought once, never consumed | US$79.99 |

- One offer on `yearly`: id `free-week`, for new customers who never had this subscription, one phase, free, 7 days. None on `monthly`.
- **Other countries**: `prices.json` has the price per country in US dollars, by the price level of each country, the same ones as the iPhone app. Convert to the local currency with Play's own exchange rate and round to what looks natural there. A country not in it keeps Play's conversion of the US price.
- Benefits of the subscription (at most 4, 40 characters each): Follow voice in every take / Floating script over any app / No weekly limit / Works without a connection.

## Data safety

- **Collects data: no. Shares data: no.** Scripts, voice and videos never leave the phone. Speech is recognized on the phone. There is no account, no analytics and no advertising library.
- The app connects to the internet for two things only: Google Play's own billing and rating, and fetching the speech files of a language once from GitHub (a plain download, nothing about the person is sent).
- Encrypted in transit: yes. No account, so no account deletion.

## Permissions

- **Camera**: the app is a camera with a teleprompter over the picture. Asked for when the person presses record.
- **Microphone**: the sound of the recording, and Follow voice, which hears the reader on the phone itself while the app is on the screen and a reading runs.
- **Display over other apps** (`SYSTEM_ALERT_WINDOW`): the script in a small window over the app the person films in. Off until they press "Float over other apps", read what it is for and turn it on themselves on Android's own page. The window shows the person's script and nothing else, never an ad; it has a close button, and it closes when the app is opened again. It takes no touches outside itself and does not read what is under it. Google's page on sensitive permissions (support.google.com/googleplay/android-developer/answer/9888170, read 23 Dec 2026) names no declaration for it and asks that people are sent to the system's settings page, as the app does. Should the Console ask all the same, this paragraph is the answer: the window is the app's main use next to its own camera.
- While that window is open the app does not use the microphone or the camera. The app that films keeps both. Android tells every app, without a permission and without saying which app it is, that a recording runs (`AudioRecordingCallback`): that starts and stops the script.
- No foreground service, no accessibility service, no access to photos, contacts, location or phone. Videos the app made are added to Movies/YapScroll through MediaStore, which needs no permission.

## Note for the reviewer

No account is needed. The app opens on a short script. Press the play button (Practice), allow the microphone and read the text out loud: it moves with your voice and waits when you pause. The first time, the app fetches the English speech files (71 MB); until they are there the text moves at a steady speed while you speak. Press the red button, allow the camera, and the same happens while a video is recorded. The video is saved to Movies/YapScroll and does not show the text. "Fixed speed" scrolls without listening. In Settings, "Get YapScroll Pro" shows the three plans.

"Float over other apps", under the script, opens Android's page for that permission. Turn YapScroll on there: a window with the script appears at once. Open any camera app and start a recording there: the text scrolls over it at a fixed speed and stops with the recording (its play button does the same). Pull the bar to move the window and its corner to change its size.
