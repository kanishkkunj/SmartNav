package com.smartnav.core;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;

public class CSVLogger {
  private PrintWriter imuOut;
  private PrintWriter drOut;
  private PrintWriter slamOut;

  public void start(File dir) throws Exception {
    if (!dir.exists()) dir.mkdirs();
    imuOut = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "imu.csv"), true)));
    drOut = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "dr.csv"), true)));
    slamOut = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "slam.csv"), true)));
    imuOut.println("t_ns,ax,ay,az,gx,gy,gz");
    drOut.println("t_ns,x,y,yaw,vx,vy");
    slamOut.println("t_ns,x,z");
    flush();
  }

  public void logImu(long tNs, double ax, double ay, double az, double gx, double gy, double gz) {
    if (imuOut != null) imuOut.printf("%d,%.6f,%.6f,%.6f,%.6f,%.6f,%.6f\n", tNs, ax, ay, az, gx, gy, gz);
  }

  public void logDR(long tNs, DRProcessor.State s) {
    if (drOut != null) drOut.printf("%d,%.6f,%.6f,%.6f,%.6f,%.6f\n", tNs, s.x, s.y, s.yawRad, s.vx, s.vy);
  }

  public void logSLAM(long tNs, float x, float z) {
    if (slamOut != null) slamOut.printf("%d,%.6f,%.6f\n", tNs, x, z);
  }

  public void flush() {
    if (imuOut != null) imuOut.flush();
    if (drOut != null) drOut.flush();
    if (slamOut != null) slamOut.flush();
  }

  public void close() {
    try { if (imuOut != null) imuOut.close(); } catch (Throwable ignored) {}
    try { if (drOut != null) drOut.close(); } catch (Throwable ignored) {}
    try { if (slamOut != null) slamOut.close(); } catch (Throwable ignored) {}
  }
}


