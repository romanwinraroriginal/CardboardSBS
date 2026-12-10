package com.cardboardsbs;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.WindowManager;

/**
 * Склеивает реальный геймпад и гироскоп: скорость поворота головы подмешивается в правый стик,
 * и результат отправляется в игру на виртуальный дисплей.
 */
final class PadMixer implements SensorEventListener {

    private static final int[] AX = {
            MotionEvent.AXIS_X, MotionEvent.AXIS_Y, MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ,
            MotionEvent.AXIS_RX, MotionEvent.AXIS_RY, MotionEvent.AXIS_HAT_X, MotionEvent.AXIS_HAT_Y,
            MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_GAS};
    private static final float RATE_DZ = 0.04f; // рад/с, шум гироскопа

    private final Context ctx;
    private final Injector inj;
    private final float gain, gameDz;
    private final boolean invH, invV;
    private final float[] val = new float[AX.length];
    private final long downTime = SystemClock.uptimeMillis();

    private int deviceId = -1;
    private int source = InputDevice.SOURCE_JOYSTICK;
    private int rxAxis = MotionEvent.AXIS_Z, ryAxis = MotionEvent.AXIS_RZ;
    private int ix = 2, iy = 3;
    private volatile int displayId = -1;
    private float gx, gy;
    private boolean lastNonZero;

    private final SensorManager sm;
    private final Sensor gyro;
    private HandlerThread ht;
    private Handler h;

    PadMixer(Context ctx, Injector inj, float gain, float gameDz, boolean invH, boolean invV) {
        this.ctx = ctx; this.inj = inj;
        this.gain = gain; this.gameDz = gameDz; this.invH = invH; this.invV = invV;
        sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
        gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        findPad();
    }

    boolean hasGyro() { return gyro != null; }
    boolean hasPad() { return deviceId != -1; }
    void setDisplay(int id) { displayId = id; Debug.displayId = id; }

    private void findPad() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual()) continue;
            if ((d.getSources() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
                adopt(d);
                return;
            }
        }
    }

    private void adopt(InputDevice d) {
        deviceId = d.getId();
        boolean z = d.getMotionRange(MotionEvent.AXIS_Z) != null;
        boolean rz = d.getMotionRange(MotionEvent.AXIS_RZ) != null;
        boolean rx = d.getMotionRange(MotionEvent.AXIS_RX) != null;
        boolean ry = d.getMotionRange(MotionEvent.AXIS_RY) != null;
        if (rx && ry && !(z && rz)) { rxAxis = MotionEvent.AXIS_RX; ryAxis = MotionEvent.AXIS_RY; }
        else { rxAxis = MotionEvent.AXIS_Z; ryAxis = MotionEvent.AXIS_RZ; }
        for (int i = 0; i < AX.length; i++) {
            if (AX[i] == rxAxis) ix = i;
            if (AX[i] == ryAxis) iy = i;
        }
        Debug.pad = d.getName() + " (id " + d.getId() + ")";
        Debug.axes = "правый стик " + (rxAxis == MotionEvent.AXIS_Z ? "Z/RZ" : "RX/RY");
    }

    /** Настоящее событие геймпада: запоминаем оси и отправляем вместе с поворотом головы. */
    boolean accept(MotionEvent e) {
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK) return false;
        Debug.realMotion++;
        synchronized (this) {
            if (e.getDeviceId() != deviceId) {
                InputDevice d = e.getDevice();
                if (d != null) adopt(d); else deviceId = e.getDeviceId();
            }
            for (int i = 0; i < AX.length; i++) val[i] = e.getAxisValue(AX[i]);
            sendLocked();
        }
        return true;
    }

    private static float clamp(float v) { return v > 1f ? 1f : (v < -1f ? -1f : v); }

    private void sendLocked() {
        if (displayId < 0 || deviceId == -1) return;
        MotionEvent.PointerProperties pp = new MotionEvent.PointerProperties();
        pp.id = 0;
        pp.toolType = MotionEvent.TOOL_TYPE_UNKNOWN;
        MotionEvent.PointerCoords pc = new MotionEvent.PointerCoords();
        for (int i = 0; i < AX.length; i++) pc.setAxisValue(AX[i], val[i]);
        pc.setAxisValue(rxAxis, clamp(val[ix] + gx));
        pc.setAxisValue(ryAxis, clamp(val[iy] + gy));
        MotionEvent ev = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE,
                1, new MotionEvent.PointerProperties[]{pp}, new MotionEvent.PointerCoords[]{pc},
                0, 0, 1f, 1f, deviceId, 0, source, 0);
        inj.raw(ev, displayId);
        ev.recycle();
    }

    // ---------------- гироскоп ----------------

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            synchronized (PadMixer.this) {
                boolean nz = gx != 0f || gy != 0f;
                if (nz || lastNonZero) {
                    lastNonZero = nz;
                    sendLocked();
                }
            }
            if (h != null) h.postDelayed(this, 16);
        }
    };

    void start() {
        if (gyro == null || ht != null) return;
        ht = new HandlerThread("gyro");
        ht.start();
        h = new Handler(ht.getLooper());
        sm.registerListener(this, gyro, SensorManager.SENSOR_DELAY_GAME, h);
        h.post(tick);
    }

    void stop() {
        if (ht == null) return;
        sm.unregisterListener(this);
        h.removeCallbacks(tick);
        synchronized (this) { gx = 0f; gy = 0f; lastNonZero = false; sendLocked(); }
        ht.quitSafely();
        ht = null; h = null;
    }

    @Override public void onSensorChanged(SensorEvent e) {
        int rot = ((WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRotation();
        float vx = e.values[0], vy = e.values[1];
        float sx, sy; // вращение вокруг «правой» и «верхней» осей экрана в ландшафте
        if (rot == Surface.ROTATION_90) { sx = -vy; sy = vx; }
        else if (rot == Surface.ROTATION_270) { sx = vy; sy = -vx; }
        else { sx = vx; sy = vy; }
        float yaw = sy;    // + = голова влево
        float pitch = sx;  // + = голова вверх
        float hx = -yaw * (invH ? -1f : 1f);
        float hy = -pitch * (invV ? -1f : 1f);
        float nx = shape(hx), ny = shape(hy);
        Debug.gyroEvents++;
        Debug.lastGx = nx; Debug.lastGy = ny; Debug.lastYaw = yaw; Debug.lastPitch = pitch;
        synchronized (this) { gx = nx; gy = ny; }
    }

    private float shape(float r) {
        float a = Math.abs(r);
        if (a < RATE_DZ) return 0f;
        float s = gameDz + (a - RATE_DZ) * gain * (1f - gameDz);
        if (s > 1f) s = 1f;
        return r < 0 ? -s : s;
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) { }
}
