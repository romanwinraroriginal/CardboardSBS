package com.cardboardsbs;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import java.io.PrintWriter;
import java.io.StringWriter;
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
    private Spinner languageSpinner;
    private String lang = "ru";

    private String tr(String ru) {
        if ("en".equals(lang)) {
            switch (ru) {
                case "Открыть Shizuku": return "Open Shizuku";
                case "Игра": return "Game";
                case "Линзы": return "Lenses";
                case "Сканировать QR линз": return "Scan lens QR";
                case "Ввести ссылку из QR вручную": return "Enter QR link manually";
                case "Сбросить профиль (ручная настройка)": return "Reset profile (manual setup)";
                case "Картинка": return "Display";
                case "Разрешение виртуального экрана": return "Virtual screen resolution";
                case "Ручная настройка линз (если нет QR)": return "Manual lens setup (if no QR)";
                case "Поворот головой (гироскоп)": return "Head tracking (gyroscope)";
                case "Подстройка профиля QR": return "QR profile adjustment";
                case "Включить (нужен подключённый геймпад)": return "Enable (connected gamepad required)";
                case "Инвертировать горизонталь": return "Invert horizontal";
                case "Инвертировать вертикаль": return "Invert vertical";
                case "Перезапускать игру при старте": return "Restart game on launch";
                case "Калибровка линз (в очках)": return "Lens calibration (wear headset)";
                case "Диагностика (гироскоп и ввод)": return "Diagnostics (gyro and input)";
                case "ВКЛЮЧИТЬ": return "START";
                case "Поиск": return "Search";
                case "Выбери игру": return "Choose a game";
                case "Отмена": return "Cancel";
                case "Профиль: ручная настройка": return "Profile: manual setup";
                case "Ссылка из QR": return "QR link";
                case "Прошлый запуск упал": return "Previous run crashed";
                case "Копировать": return "Copy";
                case "Скопировано": return "Copied";
                case "Закрыть": return "Close";
                case "Shizuku не установлен": return "Shizuku is not installed";
                case "Сначала запусти Shizuku": return "Start Shizuku first";
                case "Размер картинки (больше = мельче, шире обзор)": return "Image size (larger = smaller image, wider view)";
                case "DPI виртуального экрана": return "Virtual screen DPI";
                case "Расстояние между центрами глаз (если двоится — крути)": return "Distance between eye centers (adjust if doubled)";
                case "Искажение k1": return "Distortion k1";
                case "Искажение k2": return "Distortion k2";
                case "Чувствительность": return "Sensitivity";
                case "Компенсация мёртвой зоны стика в игре": return "Game stick dead-zone compensation";
                case "Поправка масштаба (если картинка не по размеру линз)": return "Scale correction (if image doesn't fit lenses)";
                case "В очках: смотри на центральный крест. Если двоится: R1 / D-pad вправо / Громкость+ раздвигают картинки, L1 / D-pad влево / Громкость− сдвигают ближе. Когда крест стал один и чёткий, нажми B (или Назад). Значение сохранится.": return "In the headset, look at the center cross. If doubled, R1 / D-pad right / Volume+ move images apart; L1 / D-pad left / Volume− move them closer. When clear, press B (or Back). The value is saved.";
                case "Выход из режима: кнопка/жест «Назад» на телефоне. Управление: Bluetooth-геймпад.": return "Exit: use the phone's Back button/gesture. Controls: Bluetooth gamepad.";
                case "Сканер недоступен: ": return "Scanner unavailable: ";
                case "Читаю QR…": return "Reading QR…";
                case "QR не распознан (нужен QR с очков Cardboard)": return "QR not recognized (a Cardboard headset QR is required)";
                case "Профиль QR: %s\\nэкран→линза %.0f мм, между линзами %.0f мм": return "QR profile: %s\nscreen→lens %.0f mm, lens spacing %.0f mm";
                case "Shizuku не запущен. Открой Shizuku и запусти его.": return "Shizuku is not running. Open and start Shizuku.";
                case "Shizuku работает. Нужно разрешение: нажми «ВКЛЮЧИТЬ».": return "Shizuku is running. Permission required: tap START.";
                case "Shizuku готов ✓": return "Shizuku ready ✓";
                case "Разрешение отклонено. Включи его в приложении Shizuku.": return "Permission denied. Enable it in the Shizuku app.";
                default: return ru;
            }
        }
        if ("pt".equals(lang)) {
            switch (ru) {
                case "Открыть Shizuku": return "Abrir Shizuku";
                case "Игра": return "Jogo";
                case "Линзы": return "Lentes";
                case "Сканировать QR линз": return "Ler QR das lentes";
                case "Ввести ссылку из QR вручную": return "Inserir link do QR manualmente";
                case "Сбросить профиль (ручная настройка)": return "Redefinir perfil (ajuste manual)";
                case "Картинка": return "Imagem";
                case "Разрешение виртуального экрана": return "Resolução da tela virtual";
                case "Ручная настройка линз (если нет QR)": return "Ajuste manual das lentes (sem QR)";
                case "Поворот головой (гироскоп)": return "Movimento da cabeça (giroscópio)";
                case "Подстройка профиля QR": return "Ajuste do perfil QR";
                case "Включить (нужен подключённый геймпад)": return "Ativar (controle conectado necessário)";
                case "Инвертировать горизонталь": return "Inverter horizontal";
                case "Инвертировать вертикаль": return "Inverter vertical";
                case "Перезапускать игру при старте": return "Reiniciar o jogo ao iniciar";
                case "Калибровка линз (в очках)": return "Calibrar lentes (com o visor)";
                case "Диагностика (гироскоп и ввод)": return "Diagnóstico (giroscópio e entrada)";
                case "ВКЛЮЧИТЬ": return "INICIAR";
                case "Поиск": return "Pesquisar";
                case "Выбери игру": return "Escolha um jogo";
                case "Отмена": return "Cancelar";
                case "Профиль: ручная настройка": return "Perfil: ajuste manual";
                case "Ссылка из QR": return "Link do QR";
                case "Прошлый запуск упал": return "O aplicativo falhou na última execução";
                case "Копировать": return "Copiar";
                case "Скопировано": return "Copiado";
                case "Закрыть": return "Fechar";
                case "Shizuku не установлен": return "Shizuku não está instalado";
                case "Сначала запусти Shizuku": return "Inicie o Shizuku primeiro";
                case "Размер картинки (больше = мельче, шире обзор)": return "Tamanho da imagem (maior = menor imagem, visão mais ampla)";
                case "DPI виртуального экрана": return "DPI da tela virtual";
                case "Расстояние между центрами глаз (если двоится — крути)": return "Distância entre os centros dos olhos (ajuste se duplicado)";
                case "Искажение k1": return "Distorção k1";
                case "Искажение k2": return "Distorção k2";
                case "Чувствительность": return "Sensibilidade";
                case "Компенсация мёртвой зоны стика в игре": return "Compensação da zona morta do controle";
                case "Поправка масштаба (если картинка не по размеру линз)": return "Correção de escala (se a imagem não corresponder às lentes)";
                case "В очках: смотри на центральный крест. Если двоится: R1 / D-pad вправо / Громкость+ раздвигают картинки, L1 / D-pad влево / Громкость− сдвигают ближе. Когда крест стал один и чёткий, нажми B (или Назад). Значение сохранится.": return "Com o visor, olhe para a cruz central. Se duplicada, R1 / direcional direita / Volume+ afastam as imagens; L1 / direcional esquerda / Volume− aproximam. Quando estiver nítida, pressione B (ou Voltar). O valor será salvo.";
                case "Выход из режима: кнопка/жест «Назад» на телефоне. Управление: Bluetooth-геймпад.": return "Sair: use o botão/gesto Voltar do telefone. Controles: gamepad Bluetooth.";
                case "Сканер недоступен: ": return "Leitor indisponível: ";
                case "Читаю QR…": return "Lendo QR…";
                case "QR не распознан (нужен QR с очков Cardboard)": return "QR não reconhecido (é necessário um QR do visor Cardboard)";
                case "Профиль QR: %s\\nэкран→линза %.0f мм, между линзами %.0f мм": return "Perfil QR: %s\ntela→lente %.0f mm, distância entre lentes %.0f mm";
                case "Shizuku не запущен. Открой Shizuku и запусти его.": return "O Shizuku não está em execução. Abra e inicie o Shizuku.";
                case "Shizuku работает. Нужно разрешение: нажми «ВКЛЮЧИТЬ».": return "O Shizuku está em execução. Permissão necessária: toque em INICIAR.";
                case "Shizuku готов ✓": return "Shizuku pronto ✓";
                case "Разрешение отклонено. Включи его в приложении Shizuku.": return "Permissão negada. Ative-a no aplicativo Shizuku.";
                default: return ru;
            }
        }
        return ru;
    }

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
        final Context appCtx = getApplicationContext();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                Prefs.putsNow(appCtx, "crash", sw.toString());
            } catch (Throwable ignored) { }
            if (prev != null) prev.uncaughtException(t, e);
        });
        lang = Prefs.gets(this, "language", "ru");
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(24));
        sv.addView(root);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Cardboard SBS");
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        topBar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        languageSpinner = new Spinner(this);
        languageSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"🇷🇺 Русский", "🇬🇧 English", "🇧🇷 Português"}));
        languageSpinner.setSelection("en".equals(lang) ? 1 : ("pt".equals(lang) ? 2 : 0));
        languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            boolean first = true;
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (first) { first = false; return; }
                String selected = pos == 1 ? "en" : (pos == 2 ? "pt" : "ru");
                if (!selected.equals(lang)) {
                    Prefs.puts(MainActivity.this, "language", selected);
                    recreate();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
        topBar.addView(languageSpinner, new LinearLayout.LayoutParams(dp(145), ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(topBar);

        status = new TextView(this);
        status.setPadding(0, dp(8), 0, dp(8));
        root.addView(status);

        Button perm = new Button(this);
        perm.setText(tr("Открыть Shizuku"));
        perm.setOnClickListener(v -> openShizuku());
        root.addView(perm);

        header(root, tr("Игра"));
        appBtn = new Button(this);
        appBtn.setAllCaps(false);
        appBtn.setOnClickListener(v -> pickApp());
        root.addView(appBtn);
        updateAppBtn();

        header(root, tr("Линзы"));
        lensStatus = new TextView(this);
        root.addView(lensStatus);
        Button scan = new Button(this);
        scan.setText(tr("Сканировать QR линз"));
        scan.setOnClickListener(v -> scanQr());
        root.addView(scan);
        Button manual = new Button(this);
        manual.setText(tr("Ввести ссылку из QR вручную"));
        manual.setOnClickListener(v -> manualQr());
        root.addView(manual);
        Button reset = new Button(this);
        reset.setText(tr("Сбросить профиль (ручная настройка)"));
        reset.setOnClickListener(v -> { Prefs.puti(this, "qr_on", 0); refreshLens(); });
        root.addView(reset);
        refreshLens();

        header(root, tr("Картинка"));
        TextView rl = new TextView(this);
        rl.setText(tr("Разрешение виртуального экрана"));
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

        seek(root, tr("Размер картинки (больше = мельче, шире обзор)"), "scale", 50,
                p -> String.format(Locale.US, "%.2f", 0.4f + p / 100f));
        seek(root, tr("DPI виртуального экрана"), "dpi", 50, p -> String.valueOf(160 + Math.round(p * 3.2f)));

        header(root, tr("Ручная настройка линз (если нет QR)"));
        seek(root, tr("Расстояние между центрами глаз (если двоится — крути)"), "ipd2", 64,
                p -> String.format(Locale.US, "%+.3f", (p - 50) / 200f));
        seek(root, tr("Искажение k1"), "k1", 25, p -> String.format(Locale.US, "%.2f", p / 100f));
        seek(root, tr("Искажение k2"), "k2", 15, p -> String.format(Locale.US, "%.2f", p / 100f * 0.6f));

        header(root, tr("Поворот головой (гироскоп)"));
        check(root, tr("Включить (нужен подключённый геймпад)"), "gyro", 1);
        seek(root, tr("Чувствительность"), "gyro_gain", 30,
                p -> String.format(Locale.US, "%.2f", 0.1f + p / 100f * 0.9f));
        seek(root, tr("Компенсация мёртвой зоны стика в игре"), "gyro_dz", 30,
                p -> String.format(Locale.US, "%d%%", Math.round(p / 100f * 40)));
        check(root, tr("Инвертировать горизонталь"), "gyro_invh", 0);
        check(root, tr("Инвертировать вертикаль"), "gyro_invv", 0);

        header(root, tr("Подстройка профиля QR"));
        seek(root, tr("Поправка масштаба (если картинка не по размеру линз)"), "qrfix", 50,
                p -> String.format(Locale.US, "%.2f", 0.7f + p / 100f * 0.6f));

        CheckBox cb = new CheckBox(this);
        cb.setText(tr("Перезапускать игру при старте"));
        cb.setChecked(Prefs.geti(this, "restart", 1) == 1);
        cb.setOnCheckedChangeListener((v, on) -> Prefs.puti(this, "restart", on ? 1 : 0));
        root.addView(cb);

        Button calibBtn = new Button(this);
        calibBtn.setText(tr("Калибровка линз (в очках)"));
        calibBtn.setOnClickListener(v -> startActivity(new Intent(this, ViewerActivity.class).putExtra("calib", true)));
        root.addView(calibBtn);

        TextView calibHint = new TextView(this);
        calibHint.setText(tr("В очках: смотри на центральный крест. Если двоится: R1 / D-pad вправо / Громкость+ раздвигают картинки, L1 / D-pad влево / Громкость− сдвигают ближе. Когда крест стал один и чёткий, нажми B (или Назад). Значение сохранится."));
        calibHint.setPadding(0, dp(4), 0, dp(8));
        root.addView(calibHint);

        Button diag = new Button(this);
        diag.setText(tr("Диагностика (гироскоп и ввод)"));
        diag.setOnClickListener(v -> startActivity(new Intent(this, DiagActivity.class)));
        root.addView(diag);

        Button start = new Button(this);
        start.setText(tr("ВКЛЮЧИТЬ"));
        start.setTextSize(18);
        start.setOnClickListener(v -> start());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        root.addView(start, lp);

        TextView hint = new TextView(this);
        hint.setText(tr("Выход из режима: кнопка/жест «Назад» на телефоне. Управление: Bluetooth-геймпад."));
        hint.setPadding(0, dp(12), 0, 0);
        root.addView(hint);

        TextView footer = new TextView(this);
        footer.setText("Сделано Mobile_mr с ❤️");
        footer.setGravity(Gravity.CENTER);
        footer.setTextSize(13);
        footer.setPadding(0, dp(24), 0, dp(12));
        root.addView(footer);

        setContentView(sv);

        Shizuku.addBinderReceivedListenerSticky(recvL);
        Shizuku.addBinderDeadListener(deadL);
        Shizuku.addRequestPermissionResultListener(permL);
        refresh();
        showLastCrash();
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
        search.setHint(tr("Поиск"));
        search.setSingleLine(true);
        box.addView(search);
        ListView lv = new ListView(this);
        lv.setAdapter(ad);
        box.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        final Dialog dlg = new AlertDialog.Builder(this)
                .setTitle(tr("Выбери игру"))
                .setView(box)
                .setNegativeButton(tr("Отмена"), null)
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
            lensStatus.setText(tr("Профиль: ручная настройка"));
        } else {
            lensStatus.setText(String.format(Locale.US, tr("Профиль QR: %s\nэкран→линза %.0f мм, между линзами %.0f мм"),
                    Prefs.gets(this, "qr_name", "Cardboard"), qr[0] * 1000, qr[1] * 1000));
        }
    }

    private void scanQr() {
        try {
            GmsBarcodeScannerOptions opts = new GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                    .build();
            GmsBarcodeScanning.getClient(this, opts).startScan()
                    .addOnSuccessListener(bc -> {
                        String t = bc.getRawValue();
                        if (t != null) handleQr(t);
                    })
                    .addOnFailureListener(e -> Toast.makeText(this,
                            tr("Сканер недоступен: ") + e.getMessage() + "\nМожно ввести ссылку вручную.",
                            Toast.LENGTH_LONG).show());
        } catch (Throwable t) {
            Toast.makeText(this, tr("Сканер недоступен: ") + t + "\nМожно ввести ссылку вручную.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void manualQr() {
        final EditText et = new EditText(this);
        et.setHint("https://google.com/cardboard/cfg?p=...");
        new AlertDialog.Builder(this)
                .setTitle(tr("Ссылка из QR"))
                .setView(et)
                .setPositiveButton("OK", (d, w) -> {
                    String t = et.getText().toString().trim();
                    if (!t.isEmpty()) handleQr(t);
                })
                .setNegativeButton(tr("Отмена"), null)
                .show();
    }

    private void showLastCrash() {
        final String c = Prefs.gets(this, "crash", null);
        if (c == null) return;
        Prefs.puts(this, "crash", null);
        TextView tv = new TextView(this);
        tv.setText(c.length() > 3500 ? c.substring(0, 3500) : c);
        tv.setTextIsSelectable(true);
        tv.setTextSize(11);
        tv.setPadding(dp(16), dp(8), dp(16), dp(8));
        ScrollView box = new ScrollView(this);
        box.addView(tv);
        new AlertDialog.Builder(this)
                .setTitle(tr("Прошлый запуск упал"))
                .setView(box)
                .setPositiveButton(tr("Копировать"), (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("crash", c));
                    Toast.makeText(this, tr("Скопировано"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(tr("Закрыть"), null)
                .show();
    }

    private void handleQr(final String text) {
        Toast.makeText(this, tr("Читаю QR…"), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            final CardboardParams p = CardboardParams.fromUrl(text);
            runOnUiThread(() -> {
                if (p == null) {
                    Toast.makeText(this, tr("QR не распознан (нужен QR с очков Cardboard)"), Toast.LENGTH_LONG).show();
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
            s = tr("Shizuku не запущен. Открой Shizuku и запусти его.");
        } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            s = tr("Shizuku работает. Нужно разрешение: нажми «ВКЛЮЧИТЬ».");
        } else {
            s = tr("Shizuku готов ✓");
        }
        status.setText(s);
    }

    private void openShizuku() {
        Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
        if (i != null) startActivity(i);
        else Toast.makeText(this, tr("Shizuku не установлен"), Toast.LENGTH_LONG).show();
    }

    private void start() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, tr("Сначала запусти Shizuku"), Toast.LENGTH_LONG).show();
            openShizuku();
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            if (Shizuku.shouldShowRequestPermissionRationale()) {
                Toast.makeText(this, tr("Разрешение отклонено. Включи его в приложении Shizuku."), Toast.LENGTH_LONG).show();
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
