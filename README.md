# UniRC Gimbal Bridge v0.2.1

A diagnostic Android app that listens for MAVLink packets forwarded by QGroundControl and displays RC channel PWM values.

## Current scope

- Binds a UDP socket to `0.0.0.0:14552`.
- Scans UDP datagrams for MAVLink 1 or MAVLink 2 frames.
- Decodes MAVLink `RC_CHANNELS` (message ID 65).
- Displays CH1–CH18 and packet count.
- Read-only: it does not transmit MAVLink commands or control the C13 gimbal.

## QGroundControl setup

In QGroundControl, enable MAVLink forwarding and set the host to:

`localhost:14552`

Keep the existing QGC telemetry connection unchanged.

## Build without Android Studio

1. Upload the complete contents of this repository to GitHub.
2. Open **Actions**.
3. Select **Build Android APK**.
4. Run the workflow (or push to `main`).
5. Open the successful run and download artifact `UniRC-Gimbal-Bridge-v0.2.1-debug`.
6. Extract the artifact and install `app-debug.apk` on the UniRC.

## Important diagnostic note

The app must be open in the foreground while testing. If it says it is waiting for RC_CHANNELS, verify QGC forwarding is enabled and its destination is exactly `localhost:14552`. Some QGC builds may forward to localhost on a different network namespace; if so, we will need to adjust the destination based on a packet test.

This version is only a telemetry receiver. C13 control and touchscreen joystick automation are not implemented yet.


## v0.2.2 workflow correction

The workflow no longer uses `android-actions/setup-android`, which was failing while trying to install the obsolete SDK package named `tools`. It uses the runner's preinstalled Android SDK and installs only platform-tools, Android 35 platform, and build-tools 35.0.0.
