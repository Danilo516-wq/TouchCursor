package com.touchcursor.app;
import android.accessibilityservice.*; import android.content.*; import android.content.res.Configuration;
import android.graphics.*; import android.os.*; import android.util.DisplayMetrics;
import android.view.*; import android.view.accessibility.AccessibilityEvent; import android.widget.*;
import org.json.JSONObject;

public class CursorService extends AccessibilityService {
  static CursorService instance;
  private WindowManager wm; private CursorView cursor; private LinearLayout panel; private Button hide;
  private WindowManager.LayoutParams cp, pp;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private float speed = 1.4f, slop = 3; private boolean busy;

  @Override protected void onServiceConnected() { instance = this; wm = (WindowManager) getSystemService(WINDOW_SERVICE); apply(); }
  @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
  @Override public void onInterrupt() {}
  @Override public boolean onUnbind(Intent i) { remove(); instance = null; return super.onUnbind(i); }
  @Override public void onConfigurationChanged(Configuration c) { super.onConfigurationChanged(c); if (cursor != null) { clamp(cp); wm.updateViewLayout(cursor, cp); clamp(pp); wm.updateViewLayout(panel, pp); } }

  private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
  private DisplayMetrics screen() { DisplayMetrics m = new DisplayMetrics(); wm.getDefaultDisplay().getRealMetrics(m); return m; }
  private void clamp(WindowManager.LayoutParams p) { DisplayMetrics m = screen(); p.x = Math.max(0, Math.min(p.x, m.widthPixels - dp(20))); p.y = Math.max(0, Math.min(p.y, m.heightPixels - dp(20))); }

  private WindowManager.LayoutParams params(int x, int y) {
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(-2, -2,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP | Gravity.LEFT; p.x = x; p.y = y;
    if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
    if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
    return p;
  }

  void apply() {
    SharedPreferences s = getSharedPreferences("c", MODE_PRIVATE);
    if (!s.getBoolean("active", false)) { remove(); return; }
    if (cursor == null) create();
    try {
      JSONObject c = new JSONObject(s.getString("cfg", "{}"));
      cursor.size = dp(c.optInt("size", 48)); cursor.shape = c.optString("shape", "arrow");
      cursor.color = Color.parseColor(c.optString("color", "#7C5CFF"));
      cursor.setAlpha(c.optInt("alpha", 100) / 100f);
      speed = (float) c.optDouble("speed", 1.4);
      slop = dp(11 - c.optInt("sens", 8));
    } catch (Exception e) { toast("Ajustes no válidos"); }
    cursor.requestLayout(); cursor.invalidate();
  }

  private void create() {
    DisplayMetrics m = screen();
    cursor = new CursorView(this); cp = params(m.widthPixels / 2, m.heightPixels / 2);
    drag(cursor, cursor, cp, true);
    panel = new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL);
    TextView handle = new TextView(this); handle.setText("⠿ mover"); handle.setTextColor(Color.WHITE);
    handle.setBackgroundColor(0xEE0F1220); handle.setGravity(Gravity.CENTER); handle.setPadding(0, dp(10), 0, dp(10));
    panel.addView(handle);
    button("● Clic").setOnClickListener(v -> click());
    hide = button("Ocultar");
    hide.setOnClickListener(v -> { boolean show = cursor.getVisibility() != View.VISIBLE; cursor.setVisibility(show ? View.VISIBLE : View.GONE); hide.setText(show ? "Ocultar" : "Mostrar"); });
    button("✕ Cerrar").setOnClickListener(v -> { getSharedPreferences("c", MODE_PRIVATE).edit().putBoolean("active", false).apply(); remove(); });
    pp = params(m.widthPixels - dp(110), m.heightPixels / 2);
    drag(handle, panel, pp, false);
    wm.addView(cursor, cp); wm.addView(panel, pp);
    panel.setAlpha(0); panel.animate().alpha(1).setDuration(250);
  }

  private Button button(String text) { Button b = new Button(this); b.setText(text); b.setAllCaps(false); panel.addView(b, dp(100), dp(60)); return b; }

  private void drag(View touch, View window, WindowManager.LayoutParams p, boolean isCursor) {
    touch.setOnTouchListener(new View.OnTouchListener() {
      float x, y; boolean moving;
      public boolean onTouch(View v, MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { x = e.getRawX(); y = e.getRawY(); moving = false; }
        else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
          float dx = e.getRawX() - x, dy = e.getRawY() - y;
          if (!moving && Math.hypot(dx, dy) < (isCursor ? slop : dp(4))) return true;
          moving = true; float k = isCursor ? speed : 1;
          p.x += Math.round(dx * k); p.y += Math.round(dy * k); clamp(p);
          x = e.getRawX(); y = e.getRawY(); wm.updateViewLayout(window, p);
        }
        return true;
      }
    });
  }

  private void touchable(boolean on) {
    if (cursor == null) return;
    for (WindowManager.LayoutParams p : new WindowManager.LayoutParams[]{cp, pp}) {
      if (on) p.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE; else p.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    }
    wm.updateViewLayout(cursor, cp); wm.updateViewLayout(panel, pp);
  }

  private void click() {
    if (busy) return;
    if (cursor.getVisibility() != View.VISIBLE) { toast("Muestra el cursor primero"); return; }
    int[] at = new int[2]; cursor.getLocationOnScreen(at);
    float x = at[0] + cursor.tipX(), y = at[1] + cursor.tipY();
    busy = true; touchable(false);
    handler.postDelayed(() -> {
      Path path = new Path(); path.moveTo(x, y);
      GestureDescription g = new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path, 0, 60)).build();
      boolean sent = dispatchGesture(g, new GestureResultCallback() {
        @Override public void onCompleted(GestureDescription d) { done(); }
        @Override public void onCancelled(GestureDescription d) { done(); toast("Android canceló el toque"); }
      }, handler);
      if (!sent) { done(); toast("No se pudo enviar el toque"); }
    }, 100);
  }
  private void done() { busy = false; touchable(true); }
  private void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }
  private void remove() { if (cursor != null) { wm.removeView(cursor); wm.removeView(panel); cursor = null; panel = null; busy = false; } }
}
