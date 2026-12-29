package com.touchcursor.app;
import android.app.Activity; import android.content.*; import android.os.Bundle;
import android.provider.Settings; import android.webkit.*; import android.widget.FrameLayout;

public class MainActivity extends Activity {
  private WebView web;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    FrameLayout root = new FrameLayout(this);
    root.setFitsSystemWindows(true); root.setBackgroundColor(0xFF0F1220);
    web = new WebView(this);
    web.getSettings().setJavaScriptEnabled(true);
    web.addJavascriptInterface(new Bridge(), "Android");
    web.loadUrl("file:///android_asset/index.html");
    root.addView(web); setContentView(root);
  }
  @Override protected void onResume() { super.onResume(); web.evaluateJavascript("window.refresh&&refresh()", null); }

  class Bridge {
    SharedPreferences p() { return getSharedPreferences("c", MODE_PRIVATE); }
    @JavascriptInterface public boolean ready() { return CursorService.instance != null; }
    @JavascriptInterface public boolean active() { return p().getBoolean("active", false); }
    @JavascriptInterface public String load() { return p().getString("cfg", "{}"); }
    @JavascriptInterface public void save(String json) { p().edit().putString("cfg", json).apply(); update(); }
    @JavascriptInterface public void setActive(boolean on) { p().edit().putBoolean("active", on).apply(); update(); }
    @JavascriptInterface public void openSettings() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
    void update() { runOnUiThread(() -> { if (CursorService.instance != null) CursorService.instance.apply(); }); }
  }
}
