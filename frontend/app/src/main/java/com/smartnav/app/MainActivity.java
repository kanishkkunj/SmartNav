package com.smartnav.app;

import android.content.Context;
import android.content.pm.PackageManager;
import android.Manifest;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.smartnav.app.views.TopDownPlotView;
import com.smartnav.app.ar.ARCoreController;
import com.smartnav.app.ar.ARRenderer;
import com.smartnav.core.DRProcessor;
import com.smartnav.core.CSVLogger;

import java.util.List;

public class MainActivity extends AppCompatActivity {
  private SensorManager sensorManager;
  private Sensor accel;
  private Sensor gyro;

  private final float[] lastAcc = new float[3];
  private final float[] lastGyro = new float[3];
  private long lastTimestampNanos = -1L;

  private final DRProcessor drProcessor = new DRProcessor();
  private TopDownPlotView plotView;
  private final Handler uiHandler = new Handler(Looper.getMainLooper());
  private final ARCoreController arController = new ARCoreController();
  private CSVLogger logger;
  private TextView txtMetrics;
  private android.opengl.GLSurfaceView glSurfaceView;

  private final SensorEventListener listener = new SensorEventListener() {
    @Override
    public void onSensorChanged(SensorEvent event) {
      if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
        System.arraycopy(event.values, 0, lastAcc, 0, 3);
        lastTimestampNanos = event.timestamp;
      } else if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
        System.arraycopy(event.values, 0, lastGyro, 0, 3);
        lastTimestampNanos = event.timestamp;
      } else {
        return;
      }

      if (lastTimestampNanos > 0) {
        drProcessor.update(
          lastAcc[0], lastAcc[1], lastAcc[2],
          lastGyro[0], lastGyro[1], lastGyro[2],
          lastTimestampNanos
        );
        if (logger != null) {
          logger.logImu(lastTimestampNanos, lastAcc[0], lastAcc[1], lastAcc[2], lastGyro[0], lastGyro[1], lastGyro[2]);
          logger.logDR(lastTimestampNanos, drProcessor.getState());
        }
        List<float[]> path = drProcessor.getPath();
        uiHandler.post(() -> {
          plotView.setDRPoints(path);
          updateMetrics();
        });
      }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }
  };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);
    plotView = findViewById(R.id.plotView);
    txtMetrics = findViewById(R.id.txtMetrics);
    glSurfaceView = findViewById(R.id.cameraSurface);
    glSurfaceView.setEGLContextClientVersion(2);
    glSurfaceView.setRenderer(new ARRenderer(arController));
    glSurfaceView.setRenderMode(android.opengl.GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    findViewById(R.id.btnReset).setOnClickListener(v -> {
      drProcessor.reset();
      arController.reset();
      plotView.setDRPoints(drProcessor.getPath());
      plotView.setSLAMPoints(arController.getSlamPoints());
      updateMetrics();
      // Reset IMU timestamp to avoid a large dt or immediate integration after reset
      lastTimestampNanos = -1L;
      lastAcc[0] = lastAcc[1] = lastAcc[2] = 0f;
      lastGyro[0] = lastGyro[1] = lastGyro[2] = 0f;
    });

    sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
    accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    gyro = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

    findViewById(R.id.toggleDR).setOnClickListener(v ->
      plotView.setShowDR(((android.widget.CheckBox) v).isChecked())
    );
    findViewById(R.id.toggleSLAM).setOnClickListener(v ->
      plotView.setShowSLAM(((android.widget.CheckBox) v).isChecked())
    );

    ensureCameraPermission();
  }

  private void ensureCameraPermission() {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
      ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 10);
    }
  }

  @Override
  public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    if (requestCode == 10 && grantResults != null && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
      try {
        arController.resume(this);
        if (glSurfaceView != null) glSurfaceView.onResume();
      } catch (Exception ignored) { }
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (glSurfaceView != null) glSurfaceView.onResume();
    if (accel != null) sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_NORMAL);
    if (gyro != null) sensorManager.registerListener(listener, gyro, SensorManager.SENSOR_DELAY_NORMAL);
    try {
      arController.setPoseListener(() -> uiHandler.post(() -> {
        plotView.setSLAMPoints(arController.getSlamPoints());
        updateMetrics();
      }));
      arController.resume(this);
    } catch (Exception ignored) { }

    try {
      logger = new CSVLogger();
      java.io.File dir = getExternalFilesDir(null);
      if (dir != null) logger.start(dir);
    } catch (Exception ignored) { }
    arController.setLogger(logger);
  }

  @Override
  protected void onPause() {
    super.onPause();
    if (glSurfaceView != null) glSurfaceView.onPause();
    sensorManager.unregisterListener(listener);
    arController.pause();
    if (logger != null) {
      logger.flush();
      logger.close();
      logger = null;
    }
  }

  private void updateMetrics() {
    List<float[]> dr = drProcessor.getPath();
    List<float[]> slam = arController.getSlamPoints();
    if (dr.isEmpty() || slam.isEmpty() || txtMetrics == null) return;
    float[] pdr = dr.get(dr.size() - 1);
    float[] pslam = slam.get(slam.size() - 1);
    double dx = pdr[0] - pslam[0];
    double dy = pdr[1] - pslam[1];
    double e = Math.sqrt(dx * dx + dy * dy);
    txtMetrics.setText(String.format(java.util.Locale.US, "E: %.2f m", e));
  }
}


