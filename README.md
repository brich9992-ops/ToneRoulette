# ToneRoulette 🎰🔔

Spin a wheel, get a new ringtone and message tone. Pulls free Creative Commons sounds from the internet (Openverse: Freesound + Wikimedia Commons).

## Features
- **Spin wheel**: tap it to randomly swap your ringtone and message tone
- **Discover**: search any sound or tap a vibe; preview, then add it to your Ring or Msg pool
- **Feeling Lucky**: fills both pools automatically with sounds that are the right length
- **Mood Dial**: Chill / Hype / Retro / Wild / Mine. The wheel only picks moods you turn on
- **Hearts**: tones you heart come up 3× as often
- **Night Mode**: 10pm–7am only Chill sounds get picked
- **Mystery Mode**: hides what got picked until it rings
- **Auto-spin** every 15 min to daily, even with the app closed
- **Quick Settings tile** for one-tap spins
- Add your own audio files from your phone too

## Build it from your phone (free, using GitHub)
1. Sign up at github.com (free).
2. Tap **+** → **New repository**, name it `ToneRoulette`, then **Create repository**.
3. Tap **uploading an existing file**, pick `ToneRoulette.zip`, then **Commit changes**.
4. Tap **Add file** → **Create new file**. For the name, type exactly `.github/workflows/build.yml`. Paste in the contents of `build.yml`, then **Commit changes**.
5. Open the **Actions** tab and wait about 5 minutes for a green check.
6. Go to the repo's main page → **Releases** → newest build → tap **ToneRoulette.apk**.
7. Open the downloaded file. If Android asks, allow installs from your browser or Files app.

## First launch
- Tap **Grant permission** → turn on "Allow modifying system settings" → come back.
- Hit **🎲 Feeling lucky**, then **SPIN**.

Note: some phones (like Samsung) let the Messages app use its own tone. If texts don't change, open Messages → Settings → Notifications and set the sound to "Default".

## Build on a computer instead
Open the folder in Android Studio and press Run, or run `./gradlew assembleRelease`.
