SmartNav (Android, Java)

Folders
- frontend/: Android app UI, AR overlay, plotting
- backend/: Core logic (dead reckoning, filters, logging)
- docs/: Architecture and notes

Device
- Samsung Galaxy S22 (ARCore-supported)

Build
- Open in Android Studio (latest). The project is a multi-module Gradle build.

Run
- Connect Samsung Galaxy S22 (ARCore supported) with USB debugging.
- Build and run `frontend:app` module.
- Grant camera permission on first launch.
- Overlay shows:
  - ARCore SLAM (green) and DR (red) paths in the top-left mini-map.
  - Endpoint error (E) in bottom-right.
- Use Reset to re-zero and start a new session.

Logs
- CSV logs are saved under the app external files dir, e.g. `Android/data/com.smartnav.app/files/`:
  - imu.csv, dr.csv, slam.csv



