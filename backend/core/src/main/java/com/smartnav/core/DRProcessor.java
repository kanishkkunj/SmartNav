package com.smartnav.core;

import java.util.ArrayList;
import java.util.List;

public class DRProcessor {
  public static class State {
    public double x;
    public double y;
    public double yawRad;
    public double vx;
    public double vy;
  }

  private final State state = new State();
  private long lastNanos = -1L;
  private final double alpha = 0.02; // complementary filter weight
  private final double zuptAccelThresh = 0.3; // m/s^2 around gravity
  private final double zuptGyroThresh = 0.05; // rad/s
  private final double minAccThreshold = 0.15; // m/s^2 deadband on XY accel
  private final double minMoveDistance = 0.01; // meters to append path
  private final double startDistance = 0.05; // meters to start drawing from origin

  private final List<float[]> path = new ArrayList<>();
  private double lastAddedX = 0.0;
  private double lastAddedY = 0.0;
  private boolean started = false;

  public DRProcessor() {
    path.add(new float[] {0f, 0f});
  }

  public void reset() {
    state.x = state.y = state.vx = state.vy = state.yawRad = 0.0;
    lastNanos = -1L;
    path.clear();
    path.add(new float[] {0f, 0f});
    lastAddedX = 0.0;
    lastAddedY = 0.0;
    started = false;
  }

  // Update with IMU sample (SI units): ax, ay, az (m/s^2), gx, gy, gz (rad/s), time in nanoseconds
  public void update(double ax, double ay, double az, double gx, double gy, double gz, long timestampNanos) {
    if (lastNanos < 0) {
      lastNanos = timestampNanos;
      return;
    }
    double dt = (timestampNanos - lastNanos) / 1e9;
    lastNanos = timestampNanos;

    // Integrate yaw from gyro z (assumes device Z up when held flat)
    double yawGyro = state.yawRad + gz * dt;
    // Simple complementary blend (no magnetometer yet)
    state.yawRad = (1 - alpha) * yawGyro + alpha * state.yawRad;

    // Magnitude for simple ZUPT detection
    double accMag = Math.sqrt(ax * ax + ay * ay + az * az);
    double gyroMag = Math.sqrt(gx * gx + gy * gy + gz * gz);

    // Remove nominal gravity (approx); assumes device roughly upright
    double axNoG = ax;
    double ayNoG = ay;

    // Rotate to world XY using yaw only
    double cosY = Math.cos(state.yawRad);
    double sinY = Math.sin(state.yawRad);
    double axWorld =  cosY * axNoG - sinY * ayNoG;
    double ayWorld =  sinY * axNoG + cosY * ayNoG;

    // Deadband small accelerations
    double axy = Math.hypot(axWorld, ayWorld);
    if (axy < minAccThreshold) { axWorld = 0.0; ayWorld = 0.0; }

    // Integrate velocity and position
    state.vx += axWorld * dt;
    state.vy += ayWorld * dt;

    state.x += state.vx * dt;
    state.y += state.vy * dt;

    // ZUPT: if near stationary, damp velocities
    if (Math.abs(accMag - 9.81) < zuptAccelThresh && gyroMag < zuptGyroThresh) {
      state.vx *= 0.1;
      state.vy *= 0.1;
    }

    // Start drawing only after moving sufficiently away from origin
    if (!started) {
      double d0 = Math.hypot(state.x, state.y);
      if (d0 >= startDistance) {
        started = true;
        lastAddedX = state.x;
        lastAddedY = state.y;
        path.add(new float[] {(float) state.x, (float) state.y});
      }
      return;
    }

    // Append path point only if moved enough
    double dxAdd = state.x - lastAddedX;
    double dyAdd = state.y - lastAddedY;
    if (Math.hypot(dxAdd, dyAdd) >= minMoveDistance || path.isEmpty()) {
      path.add(new float[] {(float) state.x, (float) state.y});
      lastAddedX = state.x;
      lastAddedY = state.y;
    }
  }

  public List<float[]> getPath() {
    return path;
  }

  public State getState() {
    return state;
  }
}


