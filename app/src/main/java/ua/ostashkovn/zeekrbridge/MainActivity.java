package ua.ostashkovn.zeekrbridge;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private TextView report;
    private Button scan, copy;
    private volatile boolean closed;
    private String lastReport = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(20), dp(24), dp(24));
        root.setBackgroundColor(Color.rgb(18, 23, 31));
        scroll.addView(root);
        setContentView(scroll);
        TextView title = text("Zeekr HA Bridge", 30, Color.WHITE);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);
        root.addView(text("0.1.0  •  Read-only diagnostics", 17, 0xffa8b4c4));
        root.addView(text("Run while parked. No commands or background activity.", 16, 0xffa8b4c4));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        scan = new Button(this);
        scan.setText("Run diagnostics");
        copy = new Button(this);
        copy.setText("Copy report");
        copy.setEnabled(false);
        actions.addView(scan, new LinearLayout.LayoutParams(0, -2, 1));
        actions.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(actions);
        report = text("Ready. Tap Run diagnostics.", 19, 0xffe6edf5);
        report.setTextIsSelectable(true);
        report.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable card = new GradientDrawable();
        card.setColor(0xff212a37);
        card.setCornerRadius(dp(16));
        card.setStroke(dp(1), 0xff364354);
        report.setBackground(card);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(12);
        root.addView(report, cardParams);
        scan.setOnClickListener(v -> runDiagnostics());
        copy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Zeekr diagnostics", lastReport));
                Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private void runDiagnostics() {
        scan.setEnabled(false);
        copy.setEnabled(false);
        report.setText("Reading vehicle API…");
        Context app = getApplicationContext();
        worker.execute(() -> {
            StringBuilder out = new StringBuilder();
            out.append("Zeekr HA Bridge 0.1.0\n");
            out.append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(new Date())).append("\n");
            out.append("Android: ").append(Build.VERSION.RELEASE).append(" / API ").append(Build.VERSION.SDK_INT).append("\n");
            out.append("Model: ").append(Build.MODEL).append("\nBuild: ").append(Build.DISPLAY).append("\n");
            out.append("Network: ").append(network(app)).append("\n\n");
            out.append(EcarxProbe.read(app));
            String result = out.toString();
            runOnUiThread(() -> {
                if (closed || isFinishing()) return;
                lastReport = result;
                report.setText(result);
                scan.setEnabled(true);
                copy.setEnabled(true);
            });
        });
    }

    private static String network(Context context) {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE);
            if (cm == null) return "unavailable";
            Network active = cm.getActiveNetwork();
            NetworkCapabilities caps = active == null ? null : cm.getNetworkCapabilities(active);
            if (caps == null) return "offline / unknown";
            String transport = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "Cellular"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "Ethernet" : "Other";
            return transport + "; validated=" + caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (RuntimeException e) { return e.getClass().getSimpleName(); }
    }

    @Override protected void onDestroy() {
        closed = true;
        worker.shutdownNow();
        super.onDestroy();
    }
}
