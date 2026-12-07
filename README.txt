# UniRC Gimbal Bridge v0.2.0 — manual update

## Files
- `app/src/main/java/com/unirc/gimbalbridge/MainActivity.kt`
  Replace the repository-root `MainActivity.kt` with this file's contents.
- `AndroidManifest_PERMISSION_SNIPPET.xml`
  Ensure `<uses-permission android:name="android.permission.INTERNET" />` exists directly inside `<manifest>`, before `<application>`. Do not add it twice.

## Important
- This build listens on UDP port 14552.
- In QGroundControl, MAVLink Forwarding must be enabled with host `localhost:14552`.
- Keep the existing UDP Comm Link (14551) unchanged.
- The app only displays MAVLink `RC_CHANNELS` (message ID 65). It does not send commands or control the C13 gimbal.
- The receiver expects MAVLink 1 or MAVLink 2 packets forwarded by QGroundControl.
- If no values appear, check QGC forwarding is enabled and its destination is exactly `localhost:14552`.

## GitHub steps
1. Open the `Application` repository.
2. Open the root-level `MainActivity.kt` (not the generated `app/src/...` copy, if one exists).
3. Replace its entire contents with the supplied Kotlin file.
4. Commit the change.
5. Wait for the existing Android GitHub Actions workflow to finish.
6. Install the newly generated APK and open the bridge app while QGC is forwarding.

The workflow described in the conversation copies the repository-root `MainActivity.kt` into the app module. If your workflow has changed, preserve that project's existing package path and build setup.
