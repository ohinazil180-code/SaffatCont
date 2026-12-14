# SaFFAtChAt

Android chat app: Email/Password, Google and GitHub login (Firebase Auth),
chat (Stream Chat), audio/video calls (Stream Video), dark mode toggle.

## Setup

1. `app/google-services.json` is already in the project.
2. Server: deploy `server/` on Render (Root Directory `server`, Build `npm install`, Start `npm start`).
   Env vars: `STREAM_API_KEY`, `STREAM_API_SECRET`, `FIREBASE_SERVICE_ACCOUNT`.
3. Push to `main`. GitHub Actions builds the APK. Download `saffatchat-debug-apk` from the run.
