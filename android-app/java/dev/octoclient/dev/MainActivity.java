package dev.octoclient.dev;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetFileDescriptor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class MainActivity extends Activity {
    private static final String PREFS = "octoclient_dev";
    private static final String KEY_URL = "server_url";
    private static final int DEFAULT_PORT = 8765;
    private static final int DISCOVERY_PORT = 8766;
    private static final String DISCOVERY_REQUEST = "OCTOCLIENT_DISCOVER";
    private static final String DISCOVERY_REPLY = "OCTOCLIENT_DEV:";
    private static final String CLOUD_DISCOVERY_URL = "https://ntfy.sh/octoclient-remote-9f2c7ab41d6e4c83/json?poll=1&since=12h";
    private static final String CLOUD_PREFIX = "octo-v1|";

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final AtomicBoolean searching = new AtomicBoolean(false);
    private volatile boolean destroyed;
    private SharedPreferences prefs;
    private FrameLayout root;
    private WebView webView;
    private TextView statusText;
    private String baseUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#07070c"));
        buildSplash();
        setContentView(root);
        startAutoConnect();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView == null) {
            startAutoConnect();
        }
    }

    @Override
    protected void onDestroy() {
        destroyed = true;
        releaseWeb();
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            drawable.setStroke(dp(1), strokeColor);
        }
        return drawable;
    }

    private void buildSplash() {
        root.removeAllViews();
        LinearLayout splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER_HORIZONTAL);
        splash.setPadding(dp(26), dp(28), dp(26), dp(24));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                Color.parseColor("#180a12"), Color.parseColor("#08080f"), Color.parseColor("#0d0818")
        });
        splash.setBackground(bg);
        splash.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(150), dp(150));
        logoParams.topMargin = dp(46);
        splash.addView(logo, logoParams);

        TextView title = new TextView(this);
        title.setText("OctoClient Dev");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(14);
        splash.addView(title, titleParams);

        TextView subtitle = new TextView(this);
        subtitle.setText("Cosmetics Fernsteuerung · Safe Version");
        subtitle.setTextColor(Color.parseColor("#9492ab"));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subParams.topMargin = dp(4);
        subParams.bottomMargin = dp(34);
        splash.addView(subtitle, subParams);

        statusText = new TextView(this);
        statusText.setTextColor(Color.parseColor("#ff9aa8"));
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusText.setLineSpacing(dp(4), 1f);
        statusText.setText("Verbinde …");
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        splash.addView(statusText, statusParams);

        TextView hint = new TextView(this);
        hint.setText("Die App verbindet sich automatisch mit der API.\nIm WLAN findet sie den PC selbst, von überall über den Tunnel.");
        hint.setTextColor(Color.parseColor("#6f6d85"));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = dp(20);
        splash.addView(hint, hintParams);

        root.addView(splash);
    }

    private void setStatus(String text) {
        if (statusText != null) {
            statusText.setText(text);
        }
    }

    private void startAutoConnect() {
        if (destroyed || !searching.compareAndSet(false, true)) {
            return;
        }
        setStatus("Verbinde …");
        new Thread(new Runnable() {
            @Override
            public void run() {
                int attempt = 0;
                while (!destroyed) {
                    final String found = findServerQuick(attempt++);
                    if (found != null) {
                        baseUrl = found;
                        prefs.edit().putString(KEY_URL, found).apply();
                        ui.post(new Runnable() {
                            @Override
                            public void run() {
                                searching.set(false);
                                if (!destroyed) {
                                    showWeb(found);
                                }
                            }
                        });
                        return;
                    }
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!destroyed) {
                                setStatus("Suche Verbindung …");
                            }
                        }
                    });
                    try {
                        Thread.sleep(4000L);
                    } catch (InterruptedException interrupted) {
                        break;
                    }
                }
                searching.set(false);
            }
        }, "OctoClient-Connect").start();
    }

    private String findServerQuick(int attempt) {
        String saved = prefs.getString(KEY_URL, "");
        if (!saved.isEmpty()) {
            String normalized = normalizeUrl(saved);
            if (!normalized.isEmpty() && pingServer(normalized)) {
                return normalized;
            }
        }
        String discovered = discoverUdp();
        if (discovered != null) {
            return discovered;
        }
        if (attempt == 0 || attempt % 4 == 0) {
            String scanned = findServer();
            if (scanned != null) {
                return scanned;
            }
        }
        return discoverCloud(attempt);
    }

    private String discoverCloud(int attempt) {
        if (attempt > 0 && attempt % 2 == 1) {
            return null;
        }
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(CLOUD_DISCOVERY_URL).openConnection();
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(4500);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("bypass-tunnel-reminder", "1");
            if (connection.getResponseCode() != 200) {
                return null;
            }
            String latest = null;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) {
                        continue;
                    }
                    try {
                        org.json.JSONObject entry = new org.json.JSONObject(line);
                        String message = entry.optString("message", "");
                        if (message.startsWith(CLOUD_PREFIX)) {
                            latest = message;
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (latest == null) {
                return null;
            }
            String[] parts = latest.split("\\|", -1);
            if (parts.length < 2 || parts[1].isEmpty()) {
                return null;
            }
            String base = normalizeUrl(parts[1]);
            String key = parts.length > 2 ? parts[2] : "";
            String candidate = key.isEmpty() ? base : base + "/?key=" + key;
            if (pingServer(candidate)) {
                return candidate;
            }
        } catch (Throwable ignored) {
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return null;
    }

    private String discoverUdp() {
        DatagramSocket socket = null;
        try {
            socket = new DatagramSocket();
            socket.setBroadcast(true);
            byte[] request = DISCOVERY_REQUEST.getBytes(StandardCharsets.US_ASCII);
            List<InetAddress> targets = new ArrayList<InetAddress>();
            targets.add(InetAddress.getByName("255.255.255.255"));
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface net = interfaces.nextElement();
                if (!net.isUp() || net.isLoopback()) {
                    continue;
                }
                for (InterfaceAddress address : net.getInterfaceAddresses()) {
                    InetAddress broadcast = address.getBroadcast();
                    if (broadcast != null && !targets.contains(broadcast)) {
                        targets.add(broadcast);
                    }
                }
            }
            for (InetAddress target : targets) {
                try {
                    socket.send(new DatagramPacket(request, request.length, target, DISCOVERY_PORT));
                } catch (Throwable ignored) {
                }
            }
            long deadline = System.currentTimeMillis() + 1800L;
            while (System.currentTimeMillis() < deadline) {
                int remaining = (int) Math.max(50L, deadline - System.currentTimeMillis());
                socket.setSoTimeout(remaining);
                byte[] buffer = new byte[128];
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(packet);
                } catch (SocketTimeoutException timeout) {
                    break;
                }
                String text = new String(packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.US_ASCII).trim();
                if (!text.startsWith(DISCOVERY_REPLY)) {
                    continue;
                }
                int port = DEFAULT_PORT;
                try {
                    port = Integer.parseInt(text.substring(DISCOVERY_REPLY.length()).trim());
                } catch (NumberFormatException ignored) {
                }
                String host = packet.getAddress().getHostAddress();
                if (host == null || host.isEmpty()) {
                    continue;
                }
                String candidate = "http://" + host + ":" + port;
                if (pingServer(candidate)) {
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (socket != null) {
                try {
                    socket.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private String normalizeUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return "";
        }
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://" + value;
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private boolean pingServer(String url) {
        HttpURLConnection connection = null;
        try {
            String base = url;
            String key = "";
            int queryAt = url.indexOf("?key=");
            if (queryAt > 0) {
                base = url.substring(0, queryAt);
                key = url.substring(queryAt + 5);
            }
            String stateUrl = base + "/api/state" + (key.isEmpty() ? "" : "?key=" + key);
            connection = (HttpURLConnection) new URL(stateUrl).openConnection();
            connection.setConnectTimeout(1200);
            connection.setReadTimeout(1800);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("bypass-tunnel-reminder", "1");
            int code = connection.getResponseCode();
            if (code != 200) {
                return false;
            }
            InputStream in = connection.getInputStream();
            byte[] buffer = new byte[256];
            int read = in.read(buffer);
            in.close();
            return read > 0 && new String(buffer, 0, read, StandardCharsets.UTF_8).contains("OctoClient Dev");
        } catch (Throwable failure) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void releaseWeb() {
        if (webView != null) {
            root.removeView(webView);
            webView.destroy();
            webView = null;
        }
    }

    private void showWeb(String url) {
        if (destroyed) {
            return;
        }
        releaseWeb();
        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#07070c"));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setUserAgentString("OctoClientDev/2.2");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request != null && request.isForMainFrame() && baseUrl != null && request.getUrl() != null && request.getUrl().toString().startsWith(baseUrl)) {
                    connectionLost();
                }
            }
        });
        webView.addJavascriptInterface(new OctoBridge(url), "OctoBridge");
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        root.addView(webView, params);
        java.util.HashMap<String, String> headers = new java.util.HashMap<String, String>();
        headers.put("bypass-tunnel-reminder", "1");
        webView.loadUrl(url, headers);
    }

    private void connectionLost() {
        if (destroyed) {
            return;
        }
        releaseWeb();
        buildSplash();
        setStatus("Verbindung verloren. Suche Verbindung …");
        startAutoConnect();
    }

    private String findServer() {
        try {
            ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo info = manager == null ? null : manager.getActiveNetworkInfo();
            if (info == null || !info.isConnected()) {
                return null;
            }
            List<String> prefixes = new ArrayList<String>();
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface net = interfaces.nextElement();
                if (!net.isUp() || net.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = net.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        String host = address.getHostAddress();
                        int dot = host.lastIndexOf('.');
                        if (dot > 0) {
                            String prefix = host.substring(0, dot + 1);
                            if (!prefixes.contains(prefix)) {
                                prefixes.add(prefix);
                            }
                        }
                    }
                }
            }
            if (prefixes.isEmpty()) {
                return null;
            }
            ExecutorService pool = Executors.newFixedThreadPool(32);
            final AtomicBoolean stop = new AtomicBoolean(false);
            final String[] winner = new String[]{null};
            for (final String prefix : prefixes) {
                for (int host = 1; host <= 254; host++) {
                    if (stop.get()) {
                        break;
                    }
                    final String ip = prefix + host;
                    final int port = DEFAULT_PORT;
                    pool.execute(new Runnable() {
                        @Override
                        public void run() {
                            if (stop.get()) {
                                return;
                            }
                            Socket socket = null;
                            try {
                                socket = new Socket();
                                socket.connect(new java.net.InetSocketAddress(ip, port), 260);
                                String candidate = "http://" + ip + ":" + port;
                                if (pingServer(candidate)) {
                                    if (stop.compareAndSet(false, true)) {
                                        winner[0] = candidate;
                                    }
                                }
                            } catch (Throwable ignored) {
                            } finally {
                                if (socket != null) {
                                    try {
                                        socket.close();
                                    } catch (Throwable ignored) {
                                    }
                                }
                            }
                        }
                    });
                }
            }
            pool.shutdown();
            pool.awaitTermination(8, TimeUnit.SECONDS);
            pool.shutdownNow();
            return winner[0];
        } catch (Throwable failure) {
            return null;
        }
    }

    private final class OctoBridge {
        private final String server;

        OctoBridge(String server) {
            this.server = server;
        }

        @JavascriptInterface
        public void uploadCosmetics() {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    final String result = uploadBundle(server);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (webView != null) {
                                String js = "window.OctoBridgeResult && window.OctoBridgeResult(" + org.json.JSONObject.quote(result) + ")";
                                webView.evaluateJavascript(js, null);
                            }
                        }
                    });
                }
            }).start();
        }
    }

    private String uploadBundle(String server) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(server + "/api/cosmetics/upload").openConnection();
            connection.setConnectTimeout(6000);
            connection.setReadTimeout(300000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/zip");
            connection.setRequestProperty("bypass-tunnel-reminder", "1");
            long length = -1;
            try (AssetFileDescriptor fd = getAssets().openFd("cosmetics_bundle.zip")) {
                length = fd.getLength();
            } catch (Throwable ignored) {
            }
            if (length > 0) {
                connection.setFixedLengthStreamingMode(length);
            } else {
                connection.setChunkedStreamingMode(65536);
            }
            try (InputStream in = getAssets().open("cosmetics_bundle.zip");
                 OutputStream out = connection.getOutputStream()) {
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            }
            int code = connection.getResponseCode();
            InputStream response = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
            StringBuilder text = new StringBuilder();
            if (response != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(response, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        text.append(line);
                    }
                }
            }
            if (text.length() == 0) {
                return "{\"ok\":false,\"error\":\"HTTP " + code + "\"}";
            }
            return text.toString();
        } catch (Throwable failure) {
            return "{\"ok\":false,\"error\":\"" + String.valueOf(failure.getMessage()).replace("\"", "'") + "\"}";
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
