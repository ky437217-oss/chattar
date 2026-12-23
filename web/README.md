# Chattar Web

A Vite + React web client foundation for the existing Chattar Android/Firebase project.

## Setup

1. Create a Firebase **Web app** inside the same Firebase project used by Android.
2. Enable Google as a sign-in provider in Firebase Authentication.
3. Confirm the named Firestore database in `web/.env.example` is the same database used by Android.
4. Copy `.env.example` to `.env` and fill in the Firebase Web app config values. Never commit real secrets or service-account credentials.
5. Run `npm install`, then `npm run dev`.
6. Run `npm run build` before deployment.

## Current scope

- Google sign-in
- User profile and public directory bootstrap using the existing Android field names
- Existing conversation list and real-time message subscription
- Text message send using the existing Firestore collections and field names

This is an initial web foundation, not a complete feature-parity release. Group creation, contact discovery, status updates, attachments, calls, push notifications, moderation, and full cross-platform QA remain follow-up work.

## Deployment

Deploy the `web` directory as a Vite project on Vercel. Add the same `VITE_*` variables to the Vercel project environment. Firebase Authentication must allow the deployed domain under Authorized domains.

Firestore security rules are not changed by this web scaffold. Validate web operations against the existing rules and Firebase Emulator before public launch.

## Free Android APK distribution

The public APK release page is:
https://github.com/ky437217-oss/chattar/releases

When a signed Android release APK is ready, publish a GitHub Release and attach the file with the exact name `chattar.apk`. The website's Android APK releases link opens this page. Do not upload keystores, signing passwords, Firebase service-account files, or other private credentials to GitHub.

The APK has not been built or uploaded yet. Until a signed APK is attached to a release, visitors will not have an installable download.
