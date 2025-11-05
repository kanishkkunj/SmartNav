package com.smartnav.app.ar;

import android.app.Activity;
import android.view.Choreographer;

import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Frame;
import com.google.ar.core.Pose;
import com.google.ar.core.Session;

import java.util.ArrayList;
import java.util.List;

public class ARCoreController implements Choreographer.FrameCallback {
  private Session session;
  private boolean installRequested = false;
  private final List<float[]> slamPoints = new ArrayList<>();
  private float baseX = Float.NaN;
  private float baseZ = Float.NaN;
  private Choreographer choreographer;
  private Runnable poseListener;
  private com.smartnav.core.CSVLogger logger;

  public void ensureSession(Activity activity) throws Exception {
    if (session != null) return;
    // Check device support
    ArCoreApk.Availability availability = ArCoreApk.getInstance().checkAvailability(activity);
    if (availability.isUnsupported()) {
      throw new IllegalStateException("ARCore unsupported on this device");
    }
    // Request ARCore install if needed
    ArCoreApk.InstallStatus installStatus =
      ArCoreApk.getInstance().requestInstall(activity, !installRequested);
    switch (installStatus) {
      case INSTALL_REQUESTED:
        installRequested = true;
        return;
      case INSTALLED:
        break;
    }
    session = new Session(activity);
    com.google.ar.core.Config config = new com.google.ar.core.Config(session);
    config.setUpdateMode(com.google.ar.core.Config.UpdateMode.LATEST_CAMERA_IMAGE);
    session.configure(config);
  }

  public void resume(Activity activity) throws Exception {
    if (session == null) ensureSession(activity);
    if (session != null) session.resume();
  }

  public void pause() {
    if (choreographer != null) choreographer.removeFrameCallback(this);
    if (session != null) session.pause();
  }

  @Override
  public void doFrame(long frameTimeNanos) { /* no-op when using GLSurfaceView renderer */ }

  public List<float[]> getSlamPoints() {
    return slamPoints;
  }

  public void setPoseListener(Runnable listener) {
    this.poseListener = listener;
  }

  public void reset() {
    slamPoints.clear();
    baseX = Float.NaN;
    baseZ = Float.NaN;
  }

  public void setLogger(com.smartnav.core.CSVLogger logger) {
    this.logger = logger;
  }

  public Session getSession() { return session; }
  public void setSession(Session s) { this.session = s; }

  public float getBaseX() { return baseX; }
  public float getBaseZ() { return baseZ; }
  public void setBaseX(float v) { baseX = v; }
  public void setBaseZ(float v) { baseZ = v; }

  public void addSlamPoint(long tNs, float worldX, float worldZ) {
    if (Float.isNaN(baseX)) baseX = worldX;
    if (Float.isNaN(baseZ)) baseZ = worldZ;
    slamPoints.add(new float[] {worldX - baseX, worldZ - baseZ});
    if (logger != null) logger.logSLAM(tNs, worldX, worldZ);
    if (poseListener != null) poseListener.run();
  }
}


