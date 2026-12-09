package com.cardboardsbs;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.AdapterView;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQ = 77;
    private TextView status;
    private EditText pkg;

    private final Shizuku.OnRequestPermissionResultListener permL =
            (code, res) -> runOnUiThread(this::refresh);
    private final Shizuku.OnBinderReceivedListener recvL =
            () -> runOnUiThread(this::refresh);
    private final Shizuku.OnBinderDeadListener deadL =
            () -> runOnUiThread(this::refresh);

    private interface Fmt { String fmt(int p); }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(24));
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("Cardboard SBS");
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        status = new TextView(this);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);

        Button perm = new Button(this);
        perm.setText("Открыть Shizuku");
        perm.setOnClickListener(v -> openShizuku());
        root.addView(perm);

        label(root, "Игра (пакет)");
        pkg = new EditText(this);
        pkg.setSingleLine(true);
        pkg.setText(Prefs.gets(this, "pkg", "com.mojang.minecraftpe"));
        root.addView(pkg);

        label(root, "Разрешение виртуального экрана");
        Spinner sp = new Spinner(this);
        sp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Prefs.RES_NAMES));
        sp.setSelection(Prefs.geti(this, "res", 1));
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                Prefs.puti(MainActivity.this, "res", pos);
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        root.addView(sp);

        seek(root, "Размер картинки", "scale", 50, p -> String.format("%.2f", 0.4f + p / 100f));
        seek(root, "Расстояние между линзами", "ipd", 50, p -> String.format("%+.3f", (p - 50) / 500f));
        seek(root, "Искажение k1", "k1", 25, p -> String.format("%.2f", p / 100f));
        seek(root, "Искажение k2", "k2", 15, p -> String.format("%.2f", p / 100f * 0.6f));
        seek(root, "DPI виртуального экрана", "dpi", 50, p -> String.valueOf(160 + Math.round(p * 3.2f)));

        CheckBox cb = new CheckBox(this);
        cb.setText("Перезапускать игру при старте");
        cb.setChecked(Prefs.geti(this, "restart", 1) == 1);
        cb.setOnCheckedChangeListener((v, on) -> Prefs.puti(this, "restart", on ? 1 : 0));
        root.addView(cb);

        Button start = new Button(this);
        start.setText("ВКЛЮЧИТЬ");
        start.setTextSize(18);
        start.setOnClickListener(v -> start());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        root.addView(start, lp);

        TextView hint = new TextView(this);
        hint.setText("Выход из режима: кнопка/жест «Назад» на телефоне. Управление: Bluetooth-геймпад.");
        hint.setPadding(0, dp(12), 0, 0);
        root.addView(hint);

        setContentView(sv);

        Shizuku.addBinderReceivedListenerSticky(recvL);
        Shizuku.addBinderDeadListener(deadL);
        Shizuku.addRequestPermissionResultListener(permL);
        refresh();
    }

    private void label(LinearLayout root, String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setPadding(0, dp(12), 0, 0);
        root.addView(tv);
    }

    private void seek(LinearLayout root, String title, String key, int def, Fmt f) {
        final TextView tv = new TextView(this);
        tv.setPadding(0, dp(12), 0, 0);
        root.addView(tv);
        SeekBar sb = new SeekBar(this);
        sb.setMax(100);
        int cur = Prefs.geti(this, key, def);
        sb.setProgress(cur);
        tv.setText(title + ": " + f.fmt(cur));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                tv.setText(title + ": " + f.fmt(p));
                Prefs.puti(MainActivity.this, key, p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        root.addView(sb);
    }

    private void refresh() {
        String s;
        if (!Shizuku.pingBinder()) {
            s = "Shizuku не запущен. Открой Shizuku и запусти его.";
        } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            s = "Shizuku работает. Нужно разрешение: нажми «ВКЛЮЧИТЬ».";
        } else {
            s = "Shizuku готов ✓";
        }
        status.setText(s);
    }

    private void openShizuku() {
        Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        if (i != null) startActivity(i);
        else Toast.makeText(this, "Shizuku не установлен", Toast.LENGTH_LONG).show();
    }

    private void start() {
        Prefs.puts(this, "pkg", pkg.getText().toString().trim());
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Сначала запусти Shizuku", Toast.LENGTH_LONG).show();
            openShizuku();
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                Toast.makeText(this, "Разрешение отклонено. Включи его в приложении Shizuku.", Toast.LENGTH_LONG).show();
            } else {
                Shizuku.requestPermission(REQ);
            }
            return;
        }
        startActivity(new Intent(this, ViewerActivity.class));
    }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(recvL);
        Shizuku.removeBinderDeadListener(deadL);
        Shizuku.removeRequestPermissionResultListener(permL);
        super.onDestroy();
    }
}
