# Law Supreme (Phase 1)

Standalone Android app project for local debug APK testing. Package: `com.lawsupreme.app`.

## Phase 1 scope

- Native Kotlin + Jetpack Compose Android app (`:app`).
- Supabase email/password signup and login, with profile role read from Postgres.
- New accounts receive `student` from the database trigger. The app has no role-selection field and no client-side owner promotion path.
- Signed-in home placeholder and sign out. Content, manual access grants, native playback, and `FLAG_SECURE` are later phases.
- Supabase config is read from ignored `local.properties`; no service-role key belongs in the app.

## Configure backend

1. Create a Supabase project and enable email/password auth.
2. Copy `local.properties.example` to `local.properties`; fill in `supabase.url` and the project's publishable/anon key. Never put a service-role key in the Android app.
3. Apply `supabase/migrations/0001_profiles.sql` in the Supabase SQL editor.
4. Register a student, then promote the verified owner user using the trusted SQL shown at the bottom of the migration. Do not expose owner role changes to public signup.

Without backend configuration, the app still builds and shows a clear setup-required message; auth cannot work until the project values and migration are supplied.

## Build

Requires JDK 17+ and Android SDK platform 35. Run `./gradlew assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`. Gradle's standard debug signing is used; no release signing is configured.

## Approved data model for later phases

`profiles(id, role, display_name, created_at)`; `batches(id, title, description, thumbnail_url, price, status, created_at)`; `subjects(id, batch_id, title, sort_order)`; `videos(id, subject_id, title, thumbnail_url, duration_seconds, price, status, playback_url)`; `user_entitlements(id, user_id, batch_id nullable, video_id nullable, unlock_status, granted_at, granted_by)`. A batch entitlement unlocks its videos; an individual video entitlement unlocks that video. Students see published free content and locked previews for published paid content they have not unlocked; owners can view all statuses. Entitlement enforcement must be server-side via RLS/API and be designed in Phase 2/3 before content is shipped.

## GitHub Actions

`.github/workflows/build.yml` builds a debug APK on a GitHub-hosted Ubuntu runner and uploads it as the `law-supreme-debug-apk` artifact for 14 days. Add repository Actions secrets named `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`; the workflow writes them to an ignored, temporary `local.properties` before building and never prints them. Local builds continue to use `local.properties`.

The publishable key is embedded in the APK as required by client-side Supabase auth. It is designed for client use; protect data with database grants and RLS policies. Never put a Supabase secret/service-role key in the app.
