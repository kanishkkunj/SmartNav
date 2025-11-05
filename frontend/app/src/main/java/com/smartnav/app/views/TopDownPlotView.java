package com.smartnav.app.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class TopDownPlotView extends View {
  private final Paint gridPaint = new Paint();
  private final Paint drPaint = new Paint();
  private final Paint slamPaint = new Paint();

  private final List<float[]> drPoints = new ArrayList<>();
  private final List<float[]> slamPoints = new ArrayList<>();
  private boolean showDR = true;
  private boolean showSLAM = true;

  public TopDownPlotView(Context context) {
    super(context);
    init();
  }

  public TopDownPlotView(Context context, AttributeSet attrs) {
    super(context, attrs);
    init();
  }

  private void init() {
    gridPaint.setColor(Color.GRAY);
    gridPaint.setStrokeWidth(1f);
    drPaint.setColor(Color.RED);
    drPaint.setStrokeWidth(3f);
    slamPaint.setColor(Color.GREEN);
    slamPaint.setStrokeWidth(3f);
  }

  public void setDRPoints(List<float[]> points) {
    drPoints.clear();
    drPoints.addAll(points);
    invalidate();
  }

  public void setSLAMPoints(List<float[]> points) {
    slamPoints.clear();
    slamPoints.addAll(points);
    invalidate();
  }

  public void setShowDR(boolean show) {
    showDR = show;
    invalidate();
  }

  public void setShowSLAM(boolean show) {
    showSLAM = show;
    invalidate();
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    float w = getWidth();
    float h = getHeight();

    // simple grid
    for (int i = 0; i < w; i += 20) {
      canvas.drawLine(i, 0, i, h, gridPaint);
    }
    for (int j = 0; j < h; j += 20) {
      canvas.drawLine(0, j, w, j, gridPaint);
    }

    // Compute dynamic bounds across both paths
    float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
    float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;

    if (showDR) {
      for (float[] p : drPoints) {
        if (p == null || p.length < 2) continue;
        if (p[0] < minX) minX = p[0];
        if (p[1] < minY) minY = p[1];
        if (p[0] > maxX) maxX = p[0];
        if (p[1] > maxY) maxY = p[1];
      }
    }
    if (showSLAM) {
      for (float[] p : slamPoints) {
        if (p == null || p.length < 2) continue;
        if (p[0] < minX) minX = p[0];
        if (p[1] < minY) minY = p[1];
        if (p[0] > maxX) maxX = p[0];
        if (p[1] > maxY) maxY = p[1];
      }
    }

    if (minX == Float.POSITIVE_INFINITY) return; // nothing to draw

    float spanX = Math.max(0.001f, maxX - minX);
    float spanY = Math.max(0.001f, maxY - minY);
    float pad = 24f;
    float scale = Math.min((w - 2f * pad) / spanX, (h - 2f * pad) / spanY);
    float contentW = spanX * scale;
    float contentH = spanY * scale;
    float left = (w - contentW) / 2f;
    float top = (h - contentH) / 2f;

    if (showDR) drawPath(canvas, drPoints, drPaint, minX, minY, scale, left, top, contentH);
    if (showSLAM) drawPath(canvas, slamPoints, slamPaint, minX, minY, scale, left, top, contentH);
  }

  private void drawPath(Canvas canvas, List<float[]> pts, Paint paint,
                        float minX, float minY, float scale, float left, float top, float contentH) {
    if (pts.size() < 2) return;
    for (int i = 1; i < pts.size(); i++) {
      float[] p0 = pts.get(i - 1);
      float[] p1 = pts.get(i);
      if (p0 == null || p1 == null || p0.length < 2 || p1.length < 2) continue;
      float x0 = left + (p0[0] - minX) * scale;
      float y0 = top + contentH - (p0[1] - minY) * scale;
      float x1 = left + (p1[0] - minX) * scale;
      float y1 = top + contentH - (p1[1] - minY) * scale;
      canvas.drawLine(x0, y0, x1, y1, paint);
    }
  }
}


