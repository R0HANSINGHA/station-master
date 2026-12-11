# Switching on accounts and ads

Everything is already built into the website and the Android app. Two switches live in one file,
`site-config.json` (in this repo's top folder). Both are **off** until you fill them in.
You never need to rebuild anything: edit the file on GitHub (pencil icon), press **Commit changes**,
and the website and the app pick it up the next time they are opened with internet.

## 1. Accounts (so progress is never lost)

People sign in with an email and a password. Their progress is saved to their own record online and loads on
any phone or computer. It uses Google Firebase on the free plan.

1. Go to https://console.firebase.google.com and sign in with your Google account.
2. **Create a project** (any name, for example `station-master-prep`). Google Analytics can be off.
3. **Build > Authentication > Get started > Sign-in method > Email/Password > Enable > Save.**
4. **Build > Firestore Database > Create database.** Choose **Production mode** and a location close to your users (for India, `asia-south1` Mumbai).
5. In Firestore open the **Rules** tab, delete what is there, paste the whole of `firestore.rules` from this repo, then **Publish**.
6. **Project settings (gear icon) > General > Your apps > Web app (`</>`)**. Register an app (any name; skip hosting).
   Copy `apiKey` and `projectId` from the `firebaseConfig` shown. They are public identifiers, not secrets.
7. Edit `site-config.json`:

   ```json
   "firebase": { "apiKey": "PASTE_API_KEY", "projectId": "PASTE_PROJECT_ID" }
   ```
8. Protect the key: Google Cloud console > APIs & Services > Credentials > the browser key > **Application restrictions: Websites**
   and add `https://r0hansingha.github.io/*` (and your own domain later). This stops other sites from using your key.

Test: open the website, Settings, **Create account**, then open the site in a private window and sign in with the same email. Your progress should appear.

To delete a person's data on request: Firebase console > Authentication (delete the user) and Firestore > `users` (delete their document).

## 2. Ads (Google AdSense, website only)

* AdSense does not reliably approve free `github.io` addresses. Plan to buy a domain (usually a few hundred rupees a year),
  point it at GitHub Pages (repo Settings > Pages > Custom domain), and apply for AdSense with that domain.
  The site needs real content, the privacy policy, terms and about pages (already included) and some visitors.
* Ads never appear inside the Android app, during a test or while answering practice questions.
  (AdSense code is not allowed inside apps. The app version uses AdMob, a separate step.)
* After approval, create 1 to 3 **display ad units** and copy the numbers into `site-config.json`:

  ```json
  "ads": { "client": "ca-pub-XXXXXXXXXXXXXXXX", "slots": { "home": "1234567890", "list": "2345678901", "result": "3456789012" } }
  ```
  Leave a slot empty to skip that place.
* Add a file named `ads.txt` in the top folder with one line (use your own publisher id):
  `google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0`
* Never click your own ads, and never ask people to click them. That gets AdSense accounts banned.

## 3. Google Play version with ads (AdMob)

What is already built: the "Build Google Play version" action makes two files, shown under **Releases** as the
pre-release "Station Master Prep - Google Play files":

* `station-master-ads-preview.apk` is a separate test app ("Station Master (ads preview)") that installs next to your
  normal app and always shows Google's TEST ads. Install it on your phone first to see where the banner sits.
  The banner shows on home, lists and results; it is hidden during tests, practice and the CBAT lab.
* `station-master-play.aab` is the file you upload to Google Play. It targets Android 16, which Google Play now requires.

Your normal APK (the download link) is built separately and has no ads.

Steps only you can do (they need your identity or payment):

1. **Play Console account.** Go to play.google.com/console and sign up as a developer (one-time fee, about $25, identity check).
2. **AdMob account.** Go to admob.google.com with the same Google account. Add an Android app, then create one **Banner** ad unit.
   Copy the **App ID** (`ca-app-pub-1234567890123456~1234567890`) and the **Banner unit ID**
   (`ca-app-pub-1234567890123456/1234567890`). On GitHub, open `android/ads.properties`, paste them after the two `=` signs and
   **Commit changes**. The action rebuilds the `.aab` in about 2 minutes. While the lines are empty it uses Google's test ads.
3. **Closed test first.** A new personal Play account must run a closed test with at least 12 testers opted in for 14 days in a row
   before it can apply for production. Upload the `.aab` to a closed testing track, add 12 testers' Gmail addresses, and keep the test untouched for 14 days.
4. **Store listing answers.**
   * Privacy policy: `https://r0hansingha.github.io/station-master/privacy.html`
   * Contains ads: yes. Target audience: 18 and over (not children).
   * Data safety: email address (accounts), app activity (your progress), and device or other IDs (advertising ID, used by AdMob).
   * Countries: choose India only to start. If you add the EU, UK or Switzerland, Google requires a consent message in the app first.
5. **Installing from Play replaces the downloaded APK.** Google signs the Play version with its own key, so people who already have the
   downloaded APK must uninstall it before installing from Play. Anyone signed in to an account gets their progress back.

Never tap your own live ads or ask others to. Use the preview app or test ads to check how they look; tapping live ads on your own phone can get the AdMob account banned.

## If you move to your own domain later

Browsers keep progress per web address, so progress saved on `r0hansingha.github.io` does not follow the app to a new
address. Ask people to create an account **before** the move (progress then comes back when they sign in), and the
Android app's web address must be updated and rebuilt.
