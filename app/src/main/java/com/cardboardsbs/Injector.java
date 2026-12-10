package com.cardboardsbs;

import android.os.IBinder;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.lang.reflect.Method;
import rikka.shizuku.ShizukuBinderWrapper;
import rikka.shizuku.SystemServiceHelper;

/** Отправляет события геймпада/клавиатуры на виртуальный дисплей через InputManager (права Shizuku). */
final class Injector {
    private final Object im;
    private final Method inject2;
    private Method inject3;
    private final Method setDisplayId;

    Injector() throws Exception {
        IBinder b = SystemServiceHelper.getSystemService("input");
        Class<?> stub = Class.forName("android.hardware.input.IInputManager$Stub");
        im = stub.getMethod("asInterface", IBinder.class).invoke(null, new ShizukuBinderWrapper(b));
        Class<?> iface = Class.forName("android.hardware.input.IInputManager");
        Method m2 = null;
        try {
            m2 = iface.getMethod("injectInputEvent", InputEvent.class, int.class);
        } catch (NoSuchMethodException ignored) {
            inject3 = iface.getMethod("injectInputEvent", InputEvent.class, int.class, int.class);
        }
        inject2 = m2;
        setDisplayId = InputEvent.class.getMethod("setDisplayId", int.class);
    }

    private void send(InputEvent ev, int displayId) {
        try {
            setDisplayId.invoke(ev, displayId);
            Object r = inject2 != null ? inject2.invoke(im, ev, 0) : inject3.invoke(im, ev, 0, -1);
            if (r instanceof Boolean && !((Boolean) r)) {
                Debug.failed++;
                Debug.lastError = "injectInputEvent вернул false";
            } else {
                Debug.sent++;
            }
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            Debug.failed++;
            Debug.lastError = c.toString();
        }
    }

    void raw(InputEvent ev, int displayId) {
        send(ev, displayId);
    }

    void key(KeyEvent e, int displayId) {
        send(new KeyEvent(e), displayId);
    }

    void motion(MotionEvent e, int displayId) {
        MotionEvent c = MotionEvent.obtain(e);
        send(c, displayId);
        c.recycle();
    }
}
