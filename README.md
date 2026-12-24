# YapScroll for Android

A teleprompter over the camera that follows your voice. You read, the words move with you; you pause, they wait; you skip a line, they find you. The video you record holds you and your voice, never the text.
Kotlin and Jetpack Compose, Android 10 and later. By the makers of [YapCam](https://yapcam.cc).

- **Listening** (`Listener.kt`, `Speech.kt`): speech recognition on the phone itself, with files fetched once per language from the release `models-1` (18 languages). No sound and no words leave the phone. In any other language, or before the files are there, the text moves at the reader's speed while they speak and waits when they pause.
- **Following** (`Follower.kt`): finds the reader's place in the script from the words heard, also after a skipped line, a repeated one or a sentence said in other words. The same rules as YapCam on the iPhone, with the same checks (`FollowerTest.kt`).
- **Camera** (`Prompter.kt`): CameraX. Videos go to Movies/YapScroll.
- **Over other apps** (`Floating.kt`): the script in a small window over the app the person films in, moved by the clock alone, since Android gives the microphone to the app that records. It starts and stops with that app's recording, which Android tells of without a permission. No service: Android keeps an app alive while its window is on the screen.
- **Remotes** (`Key.kt`): the volume buttons, a Bluetooth selfie remote, a clicker, a foot pedal or a keyboard start a take and move the script.
- **Scripts** (`Library.kt`, `ScriptFile.kt`, `ScriptLink.kt`): kept on the phone. Opens Word, PowerPoint (speaker notes), OpenDocument, RTF and text files, and scripts from yapcam.cc by their link (`yapscroll://script?id=`), also the one whose page someone installed the app from.
- **Paying** (`Shop.kt`): through the store the app came from, and in no other way. `src/play` is Google Play's edition, `src/amazon` the one for Fire tablets on Amazon's Appstore (`-Pstore=amazon`, or `store` in the `build` workflow). Those folders hold paying, the store's own links and the lines that name it; everything else is shared.
- **Build and test**: the `build` workflow runs the rules, builds the app and uses it on emulators with a recorded voice in place of the microphone (`Walk.kt`). Nothing is signed there.
- **Google Play page** (`store/`): `listing/` holds its texts, one file per language; `listing.py` checks and joins them, `play.py` reads what people type there and where the app stands, `package.py` puts a release together, `publish.py` sends it to Google Play and reads back what is there (a service account that may do this for this app alone; its key is only on the Mac that releases).
- **Release**: raise `VERSION`, run `build`, sign the build's `app-release.aab` with the upload key (it exists only where releases are made), then `publish.py release` tries it at Google Play and, with `--send`, releases it.

What it is built with, and whose work that is: [NOTICE.md](NOTICE.md).
