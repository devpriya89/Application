# UniRC Gimbal Bridge — v0.1.0 input diagnostic

This is the first Android Studio project for testing whether the UniRC 7 Pro's physical joystick is exposed to ordinary Android applications as a standard joystick/gamepad input device.

## What this build does
- Lists Android input devices.
- Listens for joystick MotionEvents while this app is in the foreground.
- Displays X/Y/Z/RZ/RX/RY axis values and device name.
- Includes an AccessibilityService foundation for a later calibrated touch-gesture bridge.

## What this build does NOT do
- It does not inject CH8/CH9 into the UniRC transmitter.
- It does not control the C13.
- It does not read analog joystick MotionEvents while another app (Skydroid) is foreground.
- It does not yet dispatch a continuous joystick drag into Skydroid.

Android normally routes analog joystick MotionEvents to the focused app. A regular background app cannot globally monitor those analog axes. If the UniRC exposes the stick through a vendor API/service, that interface will be needed for background use. The first test tells us whether the OS exposes a standard input device and what axes are available.

## Build
1. Open this folder in Android Studio.
2. Use JDK 17.
3. Let Gradle sync (Android Gradle Plugin 8.7.3; compile SDK 35).
4. Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Install on the UniRC 7 Pro.

## Hardware test
1. Open UniRC Gimbal Bridge.
2. Keep the app in the foreground.
3. Move the physical joystick through its full X/Y range.
4. Record the device name and axis values shown.
5. If values do not change, the joystick is not being delivered to this app as a standard Android joystick event. We then need SIYI's supported input interface or another exposed system service before implementing the Skydroid bridge.

## Safety
Test with the aircraft disarmed and the gimbal secured. This diagnostic build does not transmit commands.
