package com.cardboardsbs;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {

    private static final int REQ = 77;
    private TextView status, lensStatus;
    private Button appBtn;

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

        header(root, "Игра");
        appBtn = new Button(this);
        appBtn.setAllCaps(false);
        appBtn.setOnClickListener(v -> pickApp());
        root.addView(appBtn);
        updateAppBtn();

        header(root, "Линзы");
        lensStatus = new TextView(this);
        root.addView(lensStatus);
        Button scan = new Button(this);
        scan.setText("Сканировать QR линз");
        scan.setOnClickListener(v -> new IntentIntegrator(this)
                .setDesiredBarcodeFormats(IntentIntegrator.QR_CODE)
                .setPrompt("Наведи камеру на QR-код на очках")
                .setBeepEnabled(false)
                .setOrientationLocked(false)
                .initiateScan());
        root.addView(scan);
        Button reset = new Button(this);
        reset.setText("Сбросить профиль (ручная настройка)");
        reset.setOnClickListener(v -> { Prefs.puti(this, "qr_on", 0); refreshLens(); });
        root.addView(reset);
        refreshLens();

        header(root, "Картинка");
        TextView rl = new TextView(this);
        rl.setText("Разрешение виртуального экрана");
        root.addView(rl);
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

        seek(root, "Размер картинки (больше = мельче, шире обзор)", "scale", 50,
                p -> String.format(Locale.US, "%.2f", 0.4f + p / 100f));
        seek(root, "DPI виртуального экрана", "dpi", 50, p -> String.valueOf(160 + Math.round(p * 3.2f)));

        header(root, "Ручная настройка линз (если нет QR)");
        seek(root, "Расстояние между центрами глаз (если двоится — крути)", "ipd2", 64,
                p -> String.format(Locale.US, "%+.3f", (p - 50) / 200f));
        seek(root, "Искажение k1", "k1", 25, p -> String.format(Locale.US, "%.2f", p / 100f));
        seek(root, "Искажение k2", "k2", 15, p -> String.format(Locale.US, "%.2f", p / 100f * 0.6f));

        header(root, "Поворот головой (гироскоп)");
        check(root, "Включить (нужен подключённый геймпад)", "gyro", 1);
        seek(root, "Чувствительность", "gyro_gain", 30,
                p -> String.format(Locale.US, "%.2f", 0.1f + p / 100f * 0.9f));
        seek(root, "Компенсация мёртвой зоны стика в игре", "gyro_dz", 30,
                p -> String.format(Locale.US, "%d%%", Math.round(p / 100f * 40)));
        check(root, "Инвертировать горизонталь", "gyro_invh", 0);
        check(root, "Инвертировать вертикаль", "gyro_invv", 0);

        header(root, "Подстройка профиля QR");
        seek(root, "Поправка масштаба (если картинка не по размеру линз)", "qrfix", 50,
                p -> String.format(Locale.US, "%.2f", 0.7f + p / 100f * 0.6f));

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

    private void header(LinearLayout root, String t) {
        TextView tv = new TextView(this);
        tv.setText(t);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, dp(20), 0, dp(4));
        root.addView(tv);
    }

    private void check(LinearLayout root, String title, String key, int def) {
        CheckBox c = new CheckBox(this);
        c.setText(title);
        c.setChecked(Prefs.geti(this, key, def) == 1);
        c.setOnCheckedChangeListener((v, on) -> Prefs.puti(this, key, on ? 1 : 0));
        root.addView(c);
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

    // ---------------- выбор приложения ----------------

    private static final class AppItem {
        String label, pkg; ResolveInfo ri;
    }

    private void updateAppBtn() {
        String p = Prefs.gets(this, "pkg", "com.mojang.minecraftpe");
        String n = Prefs.gets(this, "pkgname", "Minecraft");
        appBtn.setText(n + "\n" + p + "\n(нажми, чтобы выбрать другую)");
    }

    private final class AppAdapter extends BaseAdapter {
        final List<AppItem> all;
        List<AppItem> shown;
        AppAdapter(List<AppItem> a) { all = a; shown = new ArrayList<>(a); }
        void filter(String q) {
            q = q.toLowerCase().trim();
            shown = new ArrayList<>();
            for (AppItem it : all) {
                if (q.isEmpty() || it.label.toLowerCase().contains(q) || it.pkg.toLowerCase().contains(q)) shown.add(it);
            }
            notifyDataSetChanged();
        }
        @Override public int getCount() { return shown.size(); }
        @Override public AppItem getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            if (v == null) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(8), dp(12), dp(8));
                ImageView iv = new ImageView(MainActivity.this);
                iv.setId(1);
                row.addView(iv, new LinearLayout.LayoutParams(dp(40), dp(40)));
                TextView tv = new TextView(MainActivity.this);
                tv.setId(2);
                tv.setPadding(dp(12), 0, 0, 0);
                row.addView(tv);
                v = row;
            }
            AppItem it = shown.get(i);
            ((ImageView) v.findViewById(1)).setImageDrawable(it.ri.loadIcon(getPackageManager()));
            ((TextView) v.findViewById(2)).setText(it.label);
            return v;
        }
    }

    private void pickApp() {
        PackageManager pm = getPackageManager();
        Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
        List<AppItem> items = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : ris) {
            String p = ri.activityInfo.packageName;
            if (p.equals(getPackageName()) || !seen.add(p)) continue;
            AppItem it = new AppItem();
            it.pkg = p;
            it.label = String.valueOf(ri.loadLabel(pm));
            it.ri = ri;
            items.add(it);
        }
        Collections.sort(items, new Comparator<AppItem>() {
            @Override public int compare(AppItem a, AppItem b) { return a.label.compareToIgnoreCase(b.label); }
        });

        final AppAdapter ad = new AppAdapter(items);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText search = new EditText(this);
        search.setHint("Поиск");
        search.setSingleLine(true);
        box.addView(search);
        ListView lv = new ListView(this);
        lv.setAdapter(ad);
        box.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        final Dialog dlg = new AlertDialog.Builder(this)
                .setTitle("Выбери игру")
                .setView(box)
                .setNegativeButton("Отмена", null)
                .create();
        lv.setOnItemClickListener((p, v, pos, id) -> {
            AppItem it = ad.getItem(pos);
            Prefs.puts(this, "pkg", it.pkg);
            Prefs.puts(this, "pkgname", it.label);
            updateAppBtn();
            dlg.dismiss();
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) { ad.filter(e.toString()); }
        });
        dlg.show();
    }

    // ---------------- QR линз ----------------

    private void refreshLens() {
        float[] qr = Prefs.qrProfile(this);
        if (qr == null) {
            lensStatus.setText("Профиль: ручная настройка");
        } else {
            lensStatus.setText(String.format(Locale.US, "Профиль QR: %s\nэкран→линза %.0f мм, между линзами %.0f мм",
                    Prefs.gets(this, "qr_name", "Cardboard"), qr[0] * 1000, qr[1] * 1000));
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        IntentResult r = IntentIntegrator.parseActivityResult(req, res, data);
        if (r != null) {
            if (r.getContents() != null) handleQr(r.getContents());
            return;
        }
        super.onActivityResult(req, res, data);
    }

    private void handleQr(final String text) {
        Toast.makeText(this, "Читаю QR…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final CardboardParams p = CardboardParams.fromUrl(text);
            runOnUiThread(() -> {
                if (p == null) {
                    Toast.makeText(this, "QR не распознан (нужен QR с очков Cardboard)", Toast.LENGTH_LONG).show();
                    return;
                }
                Prefs.puts(this, "qr_name", p.name);
                Prefs.putf(this, "qr_s2l", p.s2l);
                Prefs.putf(this, "qr_ipd", p.ipd);
                Prefs.putf(this, "qr_tray", p.tray);
                Prefs.puti(this, "qr_align", p.align);
                Prefs.putf(this, "qr_k1", p.k1);
                Prefs.putf(this, "qr_k2", p.k2);
                Prefs.puti(this, "qr_on", 1);
                refreshLens();
                Toast.makeText(this, "Профиль линз: " + p.name, Toast.LENGTH_LONG).show();
            });
        }).start();
    }

    // ---------------- Shizuku / запуск ----------------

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
