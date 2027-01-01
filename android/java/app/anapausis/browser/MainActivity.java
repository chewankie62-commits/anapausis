package app.anapausis.browser;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Anapausis for Android — a Chromium WebView browser with real multi-tab
 * browsing, a bottom toolbar, and a dark theme that follows the system.
 *
 * The Pure Web Guard checks every request (in every tab) against a local
 * domain list and a local search-query vocabulary before it leaves the
 * device; strict SafeSearch is enforced for the engines that support it and
 * YouTube runs in Restricted Mode. The Guard is a local fence, not a
 * guarantee; nothing is uploaded anywhere by this app itself.
 */
public class MainActivity extends Activity {

  /* Day palette */
  private static final int PAPER = Color.parseColor("#f4f3ed");
  private static final int SURFACE = Color.parseColor("#fcfbf8");
  private static final int INK = Color.parseColor("#202720");
  private static final int MUTED = Color.parseColor("#8a948b");
  private static final int GREEN = Color.parseColor("#355c49");
  private static final int DANGER = Color.parseColor("#b93f34");
  private static final int LINE = Color.parseColor("#e2e0d6");
  /* Night palette */
  private static final int D_PAPER = Color.parseColor("#12171c");
  private static final int D_SURFACE = Color.parseColor("#1a2129");
  private static final int D_INK = Color.parseColor("#e8eae6");
  private static final int D_MUTED = Color.parseColor("#8b968f");
  private static final int D_GREEN = Color.parseColor("#7cb59a");
  private static final int D_LINE = Color.parseColor("#28313a");

  private static final String HOME_URL = "file:///android_asset/home.html";
  private static final int MAX_TABS = 10;

  private static final class Tab {
    WebView view;
    String url = HOME_URL;
    String title = "Start Page";
  }

  private boolean dark;
  private int paper, surface, ink, muted, green, danger, line;

  private LinearLayout root;
  private LinearLayout urlShell;
  private FrameLayout tabContainer;
  private LinearLayout bottomBar;
  private LinearLayout tabDrawer;
  private TextView tabCountBadge;
  private EditText urlBox;
  private TextView guardBadge;
  private ProgressBar progress;
  private Button backBtn, fwdBtn;

  private final List<Tab> tabs = new ArrayList<Tab>();
  private int activeIndex = -1;

  private final Set<String> blockedDomains =
      java.util.Collections.synchronizedSet(new HashSet<String>());
  private final List<String[]> querySignals = new ArrayList<String[]>(); /* {category, keyword} */

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    applyTheme();
    /* The bundled filter is huge (hundreds of thousands of domains); parsing it on
     * the main thread would risk an ANR, so it loads in the background. The Guard
     * simply stays permissive until the set is populated (a moment at cold start;
     * the query-signal checks below are loaded synchronously). */
    loadQuerySignals();
    new Thread(new Runnable() { public void run() { loadBlockList(); } }, "guard-list").start();
    buildUi();
    enforceYouTubeRestricted();

    String start = HOME_URL;
    Intent inbound = getIntent();
    if (inbound != null && inbound.getData() != null) {
      String scheme = inbound.getData().getScheme();
      if ("http".equals(scheme) || "https".equals(scheme)) start = inbound.getData().toString();
    }
    if (savedInstanceState != null) {
      /* Rotation/theme change: restore each tab's URL (WebView states can't
       * survive process reload — pages reload fresh, Guard still applies). */
      java.util.ArrayList<String> saved = savedInstanceState.getStringArrayList("tabUrls");
      if (saved != null && !saved.isEmpty()) {
        for (String u : saved) {
          newTab(false);
          activeTab().view.loadUrl(u);
        }
        showActiveTab();
        return;
      }
    }
    newTab(false);
    activeTab().view.loadUrl(start);
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    java.util.ArrayList<String> urls = new java.util.ArrayList<String>();
    for (Tab t : tabs) urls.add(t.url == null ? HOME_URL : t.url);
    outState.putStringArrayList("tabUrls", urls);
  }

  private void applyTheme() {
    dark = (getResources().getConfiguration().uiMode
        & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    paper = dark ? D_PAPER : PAPER;
    surface = dark ? D_SURFACE : SURFACE;
    ink = dark ? D_INK : INK;
    muted = dark ? D_MUTED : MUTED;
    green = dark ? D_GREEN : GREEN;
    danger = dark ? Color.parseColor("#e0705f") : DANGER;
    line = dark ? D_LINE : LINE;
  }

  private void loadBlockList() {
    try {
      InputStream in = getAssets().open("guard-blocklist.json");
      StringBuilder sb = new StringBuilder();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) {
        sb.append(new String(buf, 0, n, "UTF-8"));
      }
      in.close();

      JSONObject obj = new JSONObject(sb.toString());
      Iterator<String> keys = obj.keys();
      while (keys.hasNext()) {
        JSONArray list = obj.getJSONArray(keys.next());
        for (int i = 0; i < list.length(); i++) {
          blockedDomains.add(list.getString(i).toLowerCase());
        }
      }
    } catch (Exception e) {
      android.util.Log.w("Anapausis", "Could not load Guard list: " + e.getMessage());
    }

    /* The big bundled filter (hundreds of thousands of domains: porn, gambling,
     * malware, phishing — see scripts/fetch-blocklists.sh for the sources). */
    try {
      InputStream in = getAssets().open("guard-domains.txt");
      java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(in, "UTF-8"));
      String line;
      while ((line = r.readLine()) != null) {
        String d = line.trim().toLowerCase();
        if (!d.isEmpty()) blockedDomains.add(d);
      }
      r.close();
      in.close();
      android.util.Log.i("Anapausis", "Guard community filter loaded: " + blockedDomains.size() + " domains");
    } catch (Exception e) {
      android.util.Log.w("Anapausis", "Could not load community list: " + e.getMessage());
    }
  }

  private void loadQuerySignals() {
    try {
      InputStream in = getAssets().open("guard-query-signals.json");
      StringBuilder sb = new StringBuilder();
      byte[] buf = new byte[8192];
      int n;
      while ((n = in.read(buf)) > 0) {
        sb.append(new String(buf, 0, n, "UTF-8"));
      }
      in.close();

      JSONObject obj = new JSONObject(sb.toString());
      Iterator<String> keys = obj.keys();
      while (keys.hasNext()) {
        String category = keys.next();
        JSONArray list = obj.getJSONArray(category);
        for (int i = 0; i < list.length(); i++) {
          querySignals.add(new String[] { category, list.getString(i).toLowerCase() });
        }
      }
    } catch (Exception e) {
      android.util.Log.w("Anapausis", "Could not load query signals: " + e.getMessage());
    }
  }

  /* Search queries headed to a search engine with blocked vocabulary are
   * stopped before they leave the device, mirroring the desktop Guard. */
  private String blockedQueryCategory(String url) {
    try {
      Uri u = Uri.parse(url);
      String host = u.getHost() == null ? "" : u.getHost().toLowerCase();
      if (host.startsWith("www.")) host = host.substring(4);
      boolean isSearchEngine = host.endsWith("duckduckgo.com") || host.endsWith("bing.com")
          || host.endsWith("google.com") || host.endsWith("search.brave.com")
          || host.endsWith("search.yahoo.com") || host.endsWith("yandex.com")
          || host.endsWith("startpage.com");
      if (!isSearchEngine) return null;
      String q = (u.getQueryParameter("q") != null ? u.getQueryParameter("q") : "")
          + " " + (u.getQueryParameter("text") != null ? u.getQueryParameter("text") : "")
          + " " + (u.getQueryParameter("p") != null ? u.getQueryParameter("p") : "")
          + " " + (u.getQueryParameter("query") != null ? u.getQueryParameter("query") : "");
      q = q.toLowerCase();
      if (q.trim().isEmpty()) return null;
      for (String[] signal : querySignals) {
        if (q.contains(signal[1])) return signal[0];
      }
    } catch (Exception e) { /* fall through */ }
    return null;
  }

  /* O(labels) set lookups — scales to the ~770k-domain list. */
  private boolean isBlockedHost(String host) {
    if (host == null) return false;
    String h = host.toLowerCase();
    if (h.startsWith("www.")) h = h.substring(4);
    String[] labels = h.split("\\.");
    for (int i = 0; i < labels.length - 1; i++) {
      StringBuilder sb = new StringBuilder();
      for (int j = i; j < labels.length; j++) {
        if (j > i) sb.append('.');
        sb.append(labels[j]);
      }
      if (blockedDomains.contains(sb.toString())) return true;
    }
    return false;
  }

  /* YouTube Restricted Mode is cookie-based — set the documented PREF flag
   * once at startup (merging over any existing flags is unnecessary on a
   * fresh app session; YouTube merges server-side when signed out). */
  private void enforceYouTubeRestricted() {
    try {
      CookieManager.getInstance().setCookie(".youtube.com", "PREF=f2=8000000; Path=/; Secure");
      CookieManager.getInstance().setCookie(".youtube-nocookie.com", "PREF=f2=8000000; Path=/; Secure");
      CookieManager.getInstance().flush();
    } catch (Exception e) { /* cookie store unavailable — skip */ }
  }

  /* Strict SafeSearch for every engine the desktop enforces. */
  private String enforceSafeSearch(String url) {
    try {
      Uri u = Uri.parse(url);
      String host = u.getHost() == null ? "" : u.getHost().toLowerCase();
      if (host.startsWith("www.")) host = host.substring(4);
      String path = u.getPath() == null ? "" : u.getPath();

      Uri.Builder b = u.buildUpon();
      if (host.endsWith("duckduckgo.com")) {
        b.appendQueryParameter("kp", "1");
      } else if (host.equals("bing.com") && path.startsWith("/search")) {
        b.appendQueryParameter("adlt", "strict");
      } else if (host.endsWith("google.com")) {
        String tbm = u.getQueryParameter("tbm");
        String udm = u.getQueryParameter("udm");
        boolean images = "isch".equals(tbm) || "2".equals(udm) || path.startsWith("/imgres");
        if (path.startsWith("/search") || path.startsWith("/imgres")) {
          b.appendQueryParameter("safe", "active");
        } else if (images) {
          b.appendQueryParameter("safe", "active");
        } else {
          return url;
        }
      } else if (host.equals("search.brave.com") && path.startsWith("/search")) {
        b.appendQueryParameter("safesearch", "strict");
      } else if (host.endsWith("search.yahoo.com")
          && (u.getQueryParameter("p") != null || u.getQueryParameter("q") != null)) {
        b.appendQueryParameter("vm", "r");
      } else if ((host.endsWith("yandex.com") || host.equals("ya.ru")) && path.startsWith("/search")) {
        b.appendQueryParameter("family", "yes");
      } else if (host.equals("startpage.com") && path.startsWith("/sp/search")) {
        b.appendQueryParameter("cat", "web");
        b.appendQueryParameter("plop", "1");
      } else {
        return url;
      }
      return b.build().toString();
    } catch (Exception e) {
      return url;
    }
  }

  /* ── UI ─────────────────────────────────────────────────────────── */

  private GradientDrawable roundRect(int color, int radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(radiusDp));
    return d;
  }

  private void buildUi() {
    root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(paper);

    /* ── Top bar: rounded URL card + Guard badge ──────────────── */
    LinearLayout top = new LinearLayout(this);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.setBackgroundColor(surface);
    top.setPadding(dp(10), dp(8), dp(10), dp(8));
    top.setGravity(Gravity.CENTER_VERTICAL);

    urlShell = new LinearLayout(this);
    urlShell.setOrientation(LinearLayout.HORIZONTAL);
    urlShell.setGravity(Gravity.CENTER_VERTICAL);
    urlShell.setBackground(roundRect(dark ? D_LINE : LINE, 22));
    urlShell.setPadding(dp(14), dp(7), dp(10), dp(7));

    urlBox = new EditText(this);
    urlBox.setSingleLine(true);
    urlBox.setTextSize(14);
    urlBox.setHint("Search the web safely");
    urlBox.setTextColor(ink);
    urlBox.setHintTextColor(muted);
    urlBox.setBackgroundColor(Color.TRANSPARENT);
    LinearLayout.LayoutParams urlLp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    urlBox.setLayoutParams(urlLp);
    urlBox.setBackground(null);
    urlBox.setPadding(0, 0, 0, 0);
    urlBox.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    urlBox.setInputType(android.text.InputType.TYPE_CLASS_TEXT
        | android.text.InputType.TYPE_TEXT_VARIATION_URI);
    urlBox.setOnEditorActionListener(new android.widget.TextView.OnEditorActionListener() {
      @Override
      public boolean onEditorAction(android.widget.TextView v, int actionId, android.view.KeyEvent event) {
        /* Accept any IME action and the plain Enter key; some keyboards send
         * actionId 0. A null actionId with a key event is the hardware path. */
        if (event == null || event.getAction() == android.view.KeyEvent.ACTION_DOWN
            || actionId == EditorInfo.IME_ACTION_SEARCH
            || actionId == EditorInfo.IME_ACTION_GO
            || actionId == EditorInfo.IME_NULL) {
          String q = urlBox.getText().toString().trim();
          Tab t = activeTab();
          if (findMode) {
            if (t == null) return false;
            if (q.isEmpty()) {
              findMode = false;
              t.view.clearMatches();
              urlBox.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                  | android.text.InputType.TYPE_TEXT_VARIATION_URI);
              urlBox.setHint("Search the web safely");
              return true;
            }
            t.view.findAllAsync(q);
            return true;
          }
          if (!q.isEmpty()) {
            go(q);
            return true;
          }
        }
        return false;
      }
    });
    urlShell.addView(urlBox);

    guardBadge = new TextView(this);
    guardBadge.setText("Guard");
    guardBadge.setTextColor(Color.WHITE);
    guardBadge.setTextSize(11);
    guardBadge.setPadding(dp(9), dp(4), dp(9), dp(4));
    guardBadge.setBackground(roundRect(green, 10));
    urlShell.addView(guardBadge);

    LinearLayout.LayoutParams shellLp = new LinearLayout.LayoutParams(
        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    top.addView(urlShell, shellLp);
    root.addView(top,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    /* ── Progress bar ─────────────────────────────────────────── */
    progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    progress.setProgressTintList(android.content.res.ColorStateList.valueOf(green));
    progress.setMax(100);
    progress.setVisibility(View.GONE);
    root.addView(progress,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

    /* ── Tab container (each tab's WebView lives here) ────────── */
    tabContainer = new FrameLayout(this);
    root.addView(tabContainer,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

    /* ── Bottom toolbar: back · forward · home · tabs · + ─────── */
    bottomBar = new LinearLayout(this);
    bottomBar.setOrientation(LinearLayout.HORIZONTAL);
    bottomBar.setBackgroundColor(surface);
    bottomBar.setPadding(dp(6), dp(4), dp(6), dp(4));
    bottomBar.setGravity(Gravity.CENTER);

    backBtn = navButton("‹");
    fwdBtn = navButton("›");
    Button homeBtn = navButton("⌂");
    Button newTabBtn = navButton("＋");
    Button menuBtn = navButton("⋮");

    LinearLayout tabsBtn = new LinearLayout(this);
    tabsBtn.setOrientation(LinearLayout.HORIZONTAL);
    tabsBtn.setGravity(Gravity.CENTER);
    Button tabsIcon = navButton("▢");
    tabCountBadge = new TextView(this);
    tabCountBadge.setTextSize(11);
    tabCountBadge.setTextColor(Color.WHITE);
    tabCountBadge.setBackground(roundRect(green, 9));
    tabCountBadge.setPadding(dp(6), dp(1), dp(6), dp(1));
    tabCountBadge.setText("1");
    tabsBtn.addView(tabsIcon);
    tabsBtn.addView(tabCountBadge);
    tabsBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { toggleTabDrawer(); }
    });

    backBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { Tab t = activeTab(); if (t != null && t.view.canGoBack()) t.view.goBack(); }
    });
    fwdBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { Tab t = activeTab(); if (t != null && t.view.canGoForward()) t.view.goForward(); }
    });
    homeBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { Tab t = activeTab(); if (t != null) t.view.loadUrl(HOME_URL); }
    });
    newTabBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { newTab(true); hideTabDrawer(); }
    });
    menuBtn.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { showAppMenu(v); }
    });

    bottomBar.addView(backBtn);
    bottomBar.addView(fwdBtn);
    bottomBar.addView(homeBtn);
    LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    tabsLp.setMargins(dp(6), 0, dp(6), 0);
    bottomBar.addView(tabsBtn, tabsLp);
    bottomBar.addView(newTabBtn);
    bottomBar.addView(menuBtn);

    /* Tab drawer: hidden by default, slides over the web area */
    tabDrawer = new LinearLayout(this);
    tabDrawer.setOrientation(LinearLayout.VERTICAL);
    tabDrawer.setBackgroundColor(paper);
    tabDrawer.setVisibility(View.GONE);
    tabDrawer.setPadding(dp(12), dp(10), dp(12), dp(10));

    LinearLayout drawerHead = new LinearLayout(this);
    drawerHead.setOrientation(LinearLayout.HORIZONTAL);
    TextView drawerTitle = new TextView(this);
    drawerTitle.setText("Tabs");
    drawerTitle.setTextSize(15);
    drawerTitle.setTypeface(null, android.graphics.Typeface.BOLD);
    drawerTitle.setTextColor(ink);
    drawerHead.addView(drawerTitle,
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    Button closeAll = navButton("Close all");
    closeAll.setTextColor(danger);
    closeAll.setTextSize(13);
    closeAll.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { closeAllTabs(); }
    });
    drawerHead.addView(closeAll);
    tabDrawer.addView(drawerHead, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    ScrollView drawerScroll = new ScrollView(this);
    LinearLayout drawerList = new LinearLayout(this);
    drawerList.setOrientation(LinearLayout.VERTICAL);
    drawerScroll.addView(drawerList);
    tabDrawer.addView(drawerScroll, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    tabDrawer.setTag(drawerList);

    root.addView(tabDrawer,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    tabDrawer.setVisibility(View.GONE);

    root.addView(bottomBar,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

    setContentView(root);
  }

  private Button navButton(String glyph) {
    Button b = new Button(this);
    b.setText(glyph);
    b.setTextSize(17);
    b.setPadding(dp(12), 0, dp(12), 0);
    b.setTextColor(green);
    b.setBackgroundColor(Color.TRANSPARENT);
    b.setBackground(null);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setMinimumHeight(0);
    b.setAllCaps(false);
    return b;
  }

  /* ── Tab lifecycle ──────────────────────────────────────────────── */

  private Tab activeTab() {
    return (activeIndex >= 0 && activeIndex < tabs.size()) ? tabs.get(activeIndex) : null;
  }

  private void newTab(boolean focusAddress) {
    if (tabs.size() >= MAX_TABS) {
      Toast.makeText(this, "Up to " + MAX_TABS + " tabs — close one first", Toast.LENGTH_SHORT).show();
      return;
    }
    Tab t = new Tab();
    makeWebView(t);
    tabs.add(t);
    activeIndex = tabs.size() - 1;
    showActiveTab();
    if (focusAddress) urlBox.requestFocus();
  }

  private void makeWebView(final Tab t) {
    WebView web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setLoadWithOverviewMode(true);
    s.setUseWideViewPort(true);
    s.setBuiltInZoomControls(true);
    s.setDisplayZoomControls(false);
    s.setSupportZoom(true);
    s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    s.setGeolocationEnabled(false);
    CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);

    web.setWebChromeClient(new WebChromeClient() {
      @Override
      public void onProgressChanged(WebView view, int newProgress) {
        if (activeTab() != null && view == activeTab().view) {
          progress.setProgress(newProgress);
          progress.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
        }
      }

      @Override
      public void onReceivedTitle(WebView view, String title) {
        for (Tab t : tabs) if (t.view == view) { t.title = title == null || title.trim().isEmpty() ? "Untitled" : title; }
        refreshTabDrawer();
      }
    });

    web.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
        Uri u = request.getUrl();
        String scheme = u.getScheme() == null ? "" : u.getScheme();
        if (!scheme.equals("http") && !scheme.equals("https")) return true;
        String target = enforceSafeSearch(u.toString());
        if (!target.equals(u.toString())) {
          view.loadUrl(target);
          return true;
        }
        return false;
      }

      @Override
      public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        Uri u = request.getUrl();
        String host = u.getHost();
        if (isBlockedHost(host)) {
          return blockedResponse();
        }
        if ("http".equals(u.getScheme()) || "https".equals(u.getScheme())) {
          String queryCategory = blockedQueryCategory(u.toString());
          if (queryCategory != null) {
            return blockedResponse();
          }
        }
        return null;
      }

      @Override
      public void onPageFinished(WebView view, String url) {
        for (Tab t : tabs) if (t.view == view) t.url = url;
        if (activeTab() != null && view == activeTab().view) {
          boolean isHome = url.startsWith("file:///android_asset/");
          urlBox.setText(isHome ? "" : url);
          boolean blocked = isBlockedHost(url);
          guardBadge.setText(blocked ? "!" : "Guard");
          guardBadge.setBackground(roundRect(blocked ? danger : green, 10));
        }
      }
    });

    web.setDownloadListener(new android.webkit.DownloadListener() {
      @Override
      public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                  String mimeType, long contentLength) {
        try {
          DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
          req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
          if (dm != null) dm.enqueue(req);
        } catch (Exception e) {
          android.util.Log.w("Anapausis", "download failed: " + e.getMessage());
        }
      }
    });

    t.view = web;
    tabContainer.addView(web,
        new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    web.setVisibility(View.GONE);
  }

  private WebResourceResponse blockedResponse() {
    try {
      return new WebResourceResponse("text/html", "utf-8", 403, "Blocked", null,
          getAssets().open("blocked.html"));
    } catch (Exception e) {
      return new WebResourceResponse("text/plain", "utf-8", 403, "Blocked", null,
          new ByteArrayInputStream("Blocked".getBytes()));
    }
  }

  private void showActiveTab() {
    for (int i = 0; i < tabs.size(); i++) {
      tabs.get(i).view.setVisibility(i == activeIndex ? View.VISIBLE : View.GONE);
    }
    tabDrawer.setVisibility(View.GONE);
    tabContainer.setVisibility(View.VISIBLE);
    Tab t = activeTab();
    if (t != null) {
      boolean isHome = t.url.startsWith("file:///android_asset/");
      urlBox.setText(isHome ? "" : t.url);
      guardBadge.setText(isBlockedHost(t.url) ? "!" : "Guard");
      guardBadge.setBackground(roundRect(isBlockedHost(t.url) ? danger : green, 10));
      backBtn.setEnabled(t.view.canGoBack());
      fwdBtn.setEnabled(t.view.canGoForward());
    }
    tabCountBadge.setText(String.valueOf(tabs.size()));
    refreshTabDrawer();
  }

  private void closeTab(int index) {
    if (index < 0 || index >= tabs.size()) return;
    Tab t = tabs.remove(index);
    tabContainer.removeView(t.view);
    t.view.destroy();
    if (tabs.isEmpty()) {
      activeIndex = -1;
      newTab(false);
      activeTab().view.loadUrl(HOME_URL);
      return;
    }
    if (activeIndex >= tabs.size()) activeIndex = tabs.size() - 1;
    if (activeIndex == index && activeIndex > 0) activeIndex = index - 1;
    showActiveTab();
  }

  private void closeAllTabs() {
    for (Tab t : tabs) {
      tabContainer.removeView(t.view);
      t.view.destroy();
    }
    tabs.clear();
    activeIndex = -1;
    newTab(false);
    activeTab().view.loadUrl(HOME_URL);
    Toast.makeText(this, "All tabs closed", Toast.LENGTH_SHORT).show();
  }

  private void toggleTabDrawer() {
    if (tabDrawer.getVisibility() == View.VISIBLE) {
      tabDrawer.setVisibility(View.GONE);
      tabContainer.setVisibility(View.VISIBLE);
    } else {
      refreshTabDrawer();
      tabDrawer.setVisibility(View.VISIBLE);
      tabContainer.setVisibility(View.GONE);
    }
  }

  private void hideTabDrawer() {
    tabDrawer.setVisibility(View.GONE);
    tabContainer.setVisibility(View.VISIBLE);
  }

  private void refreshTabDrawer() {
    Object tag = tabDrawer.getTag();
    if (!(tag instanceof LinearLayout)) return;
    LinearLayout list = (LinearLayout) tag;
    list.removeAllViews();
    for (int i = 0; i < tabs.size(); i++) {
      final int idx = i;
      Tab t = tabs.get(i);
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setPadding(dp(10), dp(10), dp(10), dp(10));
      row.setBackground(roundRect(i == activeIndex ? (dark ? 0x227cb59a : 0x22355c49) : (dark ? 0x14000000 : 0x0a000000), 12));

      TextView title = new TextView(this);
      String label = t.title == null ? "Untitled" : t.title;
      if (t.url != null && t.url.startsWith("file:///android_asset/")) label = "Start Page";
      title.setText((i + 1) + ". " + label);
      title.setTextSize(14);
      title.setTextColor(ink);
      title.setMaxLines(1);
      row.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

      Button close = navButton("×");
      close.setTextSize(15);
      close.setTextColor(muted);
      close.setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) { closeTab(idx); }
      });
      row.addView(close);

      row.setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) { activeIndex = idx; showActiveTab(); }
      });
      list.addView(row, new LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
    if (tabs.isEmpty()) {
      TextView empty = new TextView(this);
      empty.setText("No tabs yet");
      empty.setTextColor(muted);
      empty.setPadding(dp(10), dp(14), dp(10), dp(14));
      list.addView(empty);
    }
  }

  /* Address-bar entry: full URLs go straight there; domain-like inputs get an
   * https prefix; anything else becomes a strict-safe DuckDuckGo search. */
  private void go(String input) {
    String q = input.trim();
    String target;
    if (q.startsWith("http://") || q.startsWith("https://")) {
      target = q;
    } else if (q.matches("^\\S+\\.[a-zA-Z]{2,}(/.*)?$")) {
      target = "https://" + q;
    } else {
      target = "https://duckduckgo.com/?q=" + Uri.encode(q) + "&kp=1";
    }
    target = enforceSafeSearch(target);
    Tab t = activeTab();
    if (t != null) t.view.loadUrl(target);
  }

  private int dp(int v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }

  /* The app dropdown menu — themed to the current palette (day/night). */
  private void showAppMenu(View anchor) {
    android.widget.PopupMenu menu = new android.widget.PopupMenu(this, anchor, Gravity.END);
    menu.getMenu().add(0, 1, 0, "New tab");
    menu.getMenu().add(0, 2, 1, "Find in page");
    menu.getMenu().add(0, 3, 2, "Desktop view");
    menu.getMenu().add(0, 4, 3, "Downloads");
    menu.getMenu().add(0, 5, 4, "Clear cookies & site data");
    menu.getMenu().add(0, 6, 5, "About Anapausis");
    menu.getMenu().add(0, 7, 6, "Device-wide Guard (experimental)");
    menu.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
      @Override public boolean onMenuItemClick(android.view.MenuItem item) {
        Tab t = activeTab();
        switch (item.getItemId()) {
          case 1: newTab(true); hideTabDrawer(); return true;
          case 2:
            if (t != null) {
              urlBox.setHint("Find on page — type and press enter");
              urlBox.setText("");
              urlBox.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
              urlBox.requestFocus();
              findMode = true;
            }
            return true;
          case 3:
            if (t != null) {
              boolean on = (t.view.getSettings().getUserAgentString() + " ").contains("Mobile");
              WebSettings s = t.view.getSettings();
              s.setUseWideViewPort(!on);
              s.setLoadWithOverviewMode(!on);
              t.view.reload();
              Toast.makeText(MainActivity.this, on ? "Desktop view on" : "Mobile view on", Toast.LENGTH_SHORT).show();
            }
            return true;
          case 4:
            try {
              startActivity(new android.content.Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));
            } catch (Exception e) { Toast.makeText(MainActivity.this, "Downloads unavailable", Toast.LENGTH_SHORT).show(); }
            return true;
          case 5:
            try {
              android.webkit.CookieManager.getInstance().removeAllCookies(null);
              android.webkit.CookieManager.getInstance().flush();
              if (t != null) t.view.reload();
              Toast.makeText(MainActivity.this, "Cookies cleared", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(MainActivity.this, "Could not clear", Toast.LENGTH_SHORT).show(); }
            return true;
          case 7:
            try {
              Intent consent = android.net.VpnService.prepare(MainActivity.this);
              if (consent != null) startActivityForResult(consent, 41);
              else startService(new Intent(MainActivity.this, GuardVpnService.class));
            } catch (Exception e) { Toast.makeText(MainActivity.this, "Not available on this device", Toast.LENGTH_SHORT).show(); }
            return true;
          case 6:
            new android.app.AlertDialog.Builder(MainActivity.this)
                .setTitle("Anapausis")
                .setMessage("A quiet, guarded browser.\n\nPure Web Guard: local domain filter + strict safe search, applied before requests leave the device.\n\nNo accounts. No analytics. History stays on this phone.\n\nVersion " + appVersion())
                .setPositiveButton("Close", null)
                .show();
            return true;
        }
        return false;
      }
    });
    menu.show();
  }

  @Override
  protected void onActivityResult(int reqCode, int resultCode, Intent data) {
    super.onActivityResult(reqCode, resultCode, data);
    if (reqCode == 41) {
      if (resultCode == RESULT_OK) {
        startService(new Intent(this, GuardVpnService.class));
        Toast.makeText(this, "Device Guard is experimental — it may not filter every app yet", Toast.LENGTH_LONG).show();
      } else {
        Toast.makeText(this, "Device-wide Guard needs the VPN permission", Toast.LENGTH_LONG).show();
      }
    }
  }

  private String appVersion() {
    try {
      return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
    } catch (Exception e) { return ""; }
  }

  private boolean findMode = false;

  @Override
  public void onBackPressed() {
    if (tabDrawer != null && tabDrawer.getVisibility() == View.VISIBLE) {
      hideTabDrawer();
      return;
    }
    Tab t = activeTab();
    if (t != null && t.view.canGoBack()) t.view.goBack();
    else super.onBackPressed();
  }

  @Override
  protected void onDestroy() {
    for (Tab t : tabs) {
      if (t.view != null) t.view.destroy();
    }
    tabs.clear();
    super.onDestroy();
  }
}
