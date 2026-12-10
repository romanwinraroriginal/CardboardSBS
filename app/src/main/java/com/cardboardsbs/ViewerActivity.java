package com.cardboardsbs;

import android.app.Activity;
import android.content.Context;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;
import org.lsposed.hiddenapibypass.HiddenApiBypass;

public class ViewerActivity extends Activity implements StereoRenderer.Callback {

    private GLSurfaceView gl;
    private StereoRenderer renderer;
    private VirtualDisplay vd;
    private int displayId = -1;
    private Injector inj;
    private PadMixer mixer;
    private String pkg;
    private int w, h, dpi;
    private boolean restart;
    private boolean calib;
    private float[] qrProf;
    private float lastHat;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { HiddenApiBypass.addHiddenApiExemptions("L"); } catch (Throwable ignored) { }
        Debug.reset();
        calib = getIntent().getBooleanExtra("calib", false);

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        int[] res = Prefs.RES[Prefs.geti(this, "res", 1)];
        w = res[0]; h = res[1];
        dpi = Prefs.dpi(this);
        pkg = Prefs.gets(this, "pkg", "com.mojang.minecraftpe");
        restart = Prefs.geti(this, "restart", 1) == 1;

        if (!calib) {
            try {
                inj = new Injector();
                Debug.injectorOk = true;
            } catch (Throwable t) {
                Debug.injectorErr = String.valueOf(t);
                Toast.makeText(this, "Ввод с геймпада недоступен: " + t, Toast.LENGTH_LONG).show();
            }
        }

        if (inj != null && Prefs.geti(this, "gyro", 1) == 1) {
            mixer = new PadMixer(this, inj, Prefs.gyroGain(this), Prefs.gyroDz(this),
                    Prefs.geti(this, "gyro_invh", 0) == 1, Prefs.geti(this, "gyro_invv", 0) == 1);
            if (!mixer.hasGyro()) {
                Toast.makeText(this, "В телефоне нет гироскопа", Toast.LENGTH_LONG).show();
                mixer = null;
            } else if (!mixer.hasPad()) {
                Toast.makeText(this, "Геймпад не найден: поворот головой заработает после подключения геймпада", Toast.LENGTH_LONG).show();
            }
        }

        float[] qr = Prefs.qrProfile(this);
        qrProf = qr;
        float k1 = qr != null ? qr[4] : Prefs.k1(this);
        float k2 = qr != null ? qr[5] : Prefs.k2(this);
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(dm);
        renderer = new StereoRenderer(w, h, Prefs.scale(this), Prefs.ipd(this), k1, k2,
                qr, dm.xdpi, dm.ydpi, Prefs.qrFix(this), calib, this);
        gl = new GLSurfaceView(this);
        gl.setEGLContextClientVersion(2);
        gl.setPreserveEGLContextOnPause(true);
        gl.setRenderer(renderer);
        setContentView(gl);
        hideSystemUi();
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    /** Вызывается из GL-потока, когда готова поверхность для виртуального дисплея. */
    @Override public void onSurfaceReady(final Surface s) {
        runOnUiThread(() -> attach(s));
    }

    private void attach(Surface s) {
        if (calib) return;
        try {
            if (vd == null) {
                DisplayManager dm = (DisplayManager) getSystemService(Context.DISPLAY_SERVICE);
                vd = dm.createVirtualDisplay("CardboardSBS", w, h, dpi, s,
                        DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC
                                | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
                displayId = vd.getDisplay().getDisplayId();
                if (mixer != null) mixer.setDisplay(displayId);
                launchGame();
            } else {
                vd.setSurface(s);
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Не удалось создать виртуальный дисплей: " + t, Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void launchGame() {
        final String p = pkg.replaceAll("[^A-Za-z0-9._]", "");
        final int id = displayId;
        new Thread(() -> {
            if (restart) {
                Shell.run("am force-stop " + p);
                try { Thread.sleep(500); } catch (InterruptedException ignored) { }
            }
            Shell.run("settings put global force_resizable_activities 1");
            final String out = Shell.run("am start --display " + id
                    + " -n $(cmd package resolve-activity --brief " + p + " | tail -n 1)");
            if (out.contains("Error") || out.contains("ERR") || out.contains("Exception")) {
                runOnUiThread(() -> Toast.makeText(this, "Запуск игры: " + out, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (calib) {
            if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_BUTTON_B || k == KeyEvent.KEYCODE_BUTTON_START) {
                if (e.getAction() == KeyEvent.ACTION_UP) finish();
                return true;
            }
            int dir = 0;
            if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_DPAD_RIGHT || k == KeyEvent.KEYCODE_BUTTON_R1) dir = 1;
            if (k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_BUTTON_L1) dir = -1;
            if (dir != 0) {
                if (e.getAction() == KeyEvent.ACTION_DOWN) adjust(dir);
                return true;
            }
            return true;
        }
        boolean gamepad = (e.getSource() & android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD;
        if (k == KeyEvent.KEYCODE_BACK && !gamepad) {
            if (e.getAction() == KeyEvent.ACTION_UP) finish();
            return true;
        }
        if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_POWER) {
            return super.dispatchKeyEvent(e);
        }
        if (inj != null && displayId >= 0) {
            inj.key(e, displayId);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    /** dir = +1: картинки дальше друг от друга, -1: ближе. Сохраняется сразу. */
    private void adjust(int dir) {
        if (qrProf != null) {
            float v = qrProf[1] + dir * 0.0005f;
            v = Math.max(0.04f, Math.min(0.09f, v));
            qrProf[1] = v;
            Prefs.putf(this, "qr_ipd", v);
        } else {
            int p = Math.max(0, Math.min(100, Prefs.geti(this, "ipd2", 64) - dir));
            Prefs.puti(this, "ipd2", p);
            renderer.setIpd((p - 50) / 200f);
        }
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (calib) {
            float hat = e.getAxisValue(MotionEvent.AXIS_HAT_X);
            if (hat > 0.5f && lastHat <= 0.5f) adjust(1);
            if (hat < -0.5f && lastHat >= -0.5f) adjust(-1);
            lastHat = hat;
            return true;
        }
        if (inj != null && displayId >= 0) {
            if (mixer != null && mixer.accept(e)) return true;
            inj.motion(e, displayId);
            return true;
        }
        return super.dispatchGenericMotionEvent(e);
    }

    @Override protected void onResume() {
        super.onResume();
        gl.onResume();
        if (mixer != null) mixer.start();
    }

    @Override protected void onPause() {
        if (mixer != null) mixer.stop();
        gl.onPause();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (vd != null) { vd.release(); vd = null; }
        if (renderer != null) renderer.release();
        super.onDestroy();
    }
}
