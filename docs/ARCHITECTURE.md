Architecture Overview

Modules
- frontend:app (Android app, Java)
- backend:core (Android library with DR, filters, logging)

Key Flows
1) IMU (accel/gyro, optional magnetometer) → backend.core.DRProcessor → DR pose/trajectory
2) ARCore session → SLAM pose stream
3) Frontend renders:
   - AR overlay (camera + anchors)
   - 2D top-down plot with DR and SLAM traces

Frame Alignment
- On session start, align DR local frame to ARCore world pose (translation + yaw).
- Optional re-zero button to re-align mid-session.

Logging & Metrics
- CSV logs for IMU and poses
- Metrics: endpoint error, drift vs time (DR vs ARCore)

Next Steps
- Initialize Gradle multi-module project
- Implement DR skeleton (complementary filter + ZUPT hooks)
- Integrate ARCore and plotting view


