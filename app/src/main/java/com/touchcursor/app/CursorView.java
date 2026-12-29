package com.touchcursor.app;
import android.content.Context; import android.graphics.*; import android.view.View;

class CursorView extends View {
  int size = 120, color = Color.MAGENTA; String shape = "arrow";
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  CursorView(Context c) { super(c); }
  float tipX() { return size * (shape.equals("arrow") ? .15f : .5f); }
  float tipY() { return size * (shape.equals("arrow") ? .08f : .5f); }
  @Override protected void onMeasure(int w, int h) { setMeasuredDimension(size, size); }
  @Override protected void onDraw(Canvas c) {
    float s = size; Path p = new Path();
    if (shape.equals("arrow")) {
      float[] v = {.15f,.08f, .15f,.82f, .34f,.64f, .47f,.94f, .62f,.87f, .49f,.59f, .75f,.57f};
      p.moveTo(v[0]*s, v[1]*s); for (int i = 2; i < v.length; i += 2) p.lineTo(v[i]*s, v[i+1]*s); p.close();
      paint.setStyle(Paint.Style.FILL); paint.setColor(color); c.drawPath(p, paint);
      stroke(c, p, s*.05f, Color.WHITE);
    } else {
      p.addCircle(s/2, s/2, s*.3f, Path.Direction.CW);
      if (shape.equals("cross")) { p.moveTo(s/2, s*.05f); p.lineTo(s/2, s*.95f); p.moveTo(s*.05f, s/2); p.lineTo(s*.95f, s/2); }
      stroke(c, p, s*.11f, Color.WHITE); stroke(c, p, s*.06f, color);
      paint.setStyle(Paint.Style.FILL); c.drawCircle(s/2, s/2, s*.06f, paint);
    }
  }
  private void stroke(Canvas c, Path p, float w, int col) { paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(w); paint.setColor(col); c.drawPath(p, paint); }
}
