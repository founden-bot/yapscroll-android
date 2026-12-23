# YapScroll for Android

A teleprompter over the camera that follows your voice. You read, the words move with you; you pause, they wait; you skip a line, they find you. The video you record holds you and your voice, never the text.
Kotlin and Jetpack Compose, Android 10 and later. By the makers of [YapCam](https://yapcam.cc).

- **Listening** (`Listener.kt`, `Speech.kt`): speech recognition on the phone itself, with files fetched once per language from the release `models-1` (18 languages). No sound and no words leave the phone. In any other language, or before the files are there, the text moves at the reader's speed while they speak and waits when they pause.
- **Following** (`Follower.kt`): finds the reader's place in the script from the words heard, also after a skipped line, a repeated one or a sentence said in other words. The same rules as YapCam on the iPhone, with the same checks (`FollowerTest.kt`).
- **Camera** (`Prompter.kt`): CameraX. Videos go to Movies/YapScroll.
- **Over other apps** (`Floating.kt`): the script in a small window over the app the person films in, moved by the clock alone, since Android gives the microphone to the app that records. No service: Android keeps an app alive while its window is on the screen.
- **Scripts** (`Library.kt`, `ScriptFile.kt`): kept on the phone. Opens Word, PowerPoint (speaker notes), OpenDocument, RTF and text files.
- **Paying** (`Shop.kt`): Google Play Billing only.
- **Build and test**: the `build` workflow runs the rules, builds the app and uses it on emulators with a recorded voice in place of the microphone (`Walk.kt`). Nothing is signed there.
- **Release**: raise `VERSION`, run `build`, sign the build's `app-release.aab` with the upload key (it exists only where releases are made) and hand it to Google Play.

What it is built with, and whose work that is: [NOTICE.md](NOTICE.md).
