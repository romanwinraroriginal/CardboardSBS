package com.cardboardsbs;

import android.graphics.SurfaceTexture;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** Берёт картинку с виртуального дисплея и рисует её дважды (левый/правый глаз) с бочкообразным искажением под линзы. */
final class StereoRenderer implements GLSurfaceView.Renderer, SurfaceTexture.OnFrameAvailableListener {

    interface Callback { void onSurfaceReady(Surface s); }

    private static final String VS =
            "attribute vec2 aPos;\n" +
            "varying vec2 vUV;\n" +
            "void main(){ vUV = aPos*0.5+0.5; gl_Position = vec4(aPos,0.0,1.0); }\n";

    // p = положение пикселя относительно центра линзы в «тангенсах углов».
    // Дальше полином Cardboard: q = p*(1 + k1 r^2 + k2 r^4), по q берём точку картинки.
    private static final String FS =
            "#extension GL_OES_EGL_image_external : require\n" +
            "precision highp float;\n" +
            "varying vec2 vUV;\n" +
            "uniform samplerExternalOES uTex;\n" +
            "uniform mat4 uTexMat;\n" +
            "uniform vec2 uEyeSize, uCenter, uPxToTan;\n" +
            "uniform float uTexAspect, uScale, uK1, uK2, uCalib;\n" +
            "void main(){\n" +
            "  vec2 p = (vUV*uEyeSize - uCenter) * uPxToTan;\n" +
            "  float r2 = dot(p,p);\n" +
            "  float f = 1.0 + uK1*r2 + uK2*r2*r2;\n" +
            "  vec2 q = p * f;\n" +
            "  if (uCalib > 0.5) {\n" +
            "    float c = 0.0;\n" +
            "    float r = length(q);\n" +
            "    vec2 g = abs(fract(q*2.0+0.5)-0.5);\n" +
            "    if (min(g.x,g.y) < 0.012) c = 0.35;\n" +
            "    if (abs(q.x) < 0.012 || abs(q.y) < 0.012) c = 1.0;\n" +
            "    if (abs(r-0.5) < 0.012 || abs(r-1.0) < 0.012) c = 1.0;\n" +
            "    gl_FragColor = vec4(c, c, c, 1.0); return;\n" +
            "  }\n" +
            "  vec2 uv = vec2(q.x/(uTexAspect*uScale), q.y/uScale)*0.5 + 0.5;\n" +
            "  if (uv.x<0.0 || uv.x>1.0 || uv.y<0.0 || uv.y>1.0) { gl_FragColor = vec4(0.0,0.0,0.0,1.0); return; }\n" +
            "  gl_FragColor = texture2D(uTex, (uTexMat*vec4(uv,0.0,1.0)).xy);\n" +
            "}\n";

    private final int texW, texH;
    private final float scale, k1, k2, xdpi, ydpi, fix;
    private volatile float ipd;
    private final boolean calib;
    private final float[] qr;
    private final Callback cb;

    private int prog, tex, aPos, uTexMat, uEyeSize, uCenter, uPxToTan, uTexAspect, uScale, uK1, uK2, uCalib;
    private SurfaceTexture st;
    private Surface surface;
    private final float[] texMat = new float[16];
    private final Object lock = new Object();
    private boolean newFrame;
    private int vw = 1, vh = 1;
    private FloatBuffer quad;

    /**
     * @param ipd  ручной сдвиг центров глаз (доли ширины глаза), если qr == null
     * @param qr   профиль линз {screenToLens, interLens, trayToLens, align, k1, k2} или null
     * @param fix  поправка масштаба для профиля QR (на случай неточного dpi экрана)
     */
    StereoRenderer(int texW, int texH, float scale, float ipd, float k1, float k2,
                   float[] qr, float xdpi, float ydpi, float fix, boolean calib, Callback cb) {
        this.texW = texW; this.texH = texH;
        this.scale = scale; this.ipd = ipd; this.k1 = k1; this.k2 = k2;
        this.qr = qr; this.xdpi = xdpi; this.ydpi = ydpi; this.fix = fix;
        this.calib = calib;
        this.cb = cb;
        Matrix.setIdentityM(texMat, 0);
    }

    @Override public void onFrameAvailable(SurfaceTexture s) {
        synchronized (lock) { newFrame = true; }
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        prog = link(VS, FS);
        aPos = GLES20.glGetAttribLocation(prog, "aPos");
        uTexMat = GLES20.glGetUniformLocation(prog, "uTexMat");
        uEyeSize = GLES20.glGetUniformLocation(prog, "uEyeSize");
        uCenter = GLES20.glGetUniformLocation(prog, "uCenter");
        uPxToTan = GLES20.glGetUniformLocation(prog, "uPxToTan");
        uTexAspect = GLES20.glGetUniformLocation(prog, "uTexAspect");
        uScale = GLES20.glGetUniformLocation(prog, "uScale");
        uK1 = GLES20.glGetUniformLocation(prog, "uK1");
        uK2 = GLES20.glGetUniformLocation(prog, "uK2");
        uCalib = GLES20.glGetUniformLocation(prog, "uCalib");

        int[] t = new int[1];
        GLES20.glGenTextures(1, t, 0);
        tex = t[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

        st = new SurfaceTexture(tex);
        st.setDefaultBufferSize(texW, texH);
        st.setOnFrameAvailableListener(this);
        surface = new Surface(st);

        float[] v = {-1, -1, 1, -1, -1, 1, 1, 1};
        quad = ByteBuffer.allocateDirect(v.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        quad.put(v).position(0);

        cb.onSurfaceReady(surface);
    }

    @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
        vw = width; vh = height;
    }

    @Override public void onDrawFrame(GL10 gl) {
        synchronized (lock) {
            if (newFrame && st != null) {
                st.updateTexImage();
                st.getTransformMatrix(texMat);
                newFrame = false;
            }
        }
        GLES20.glViewport(0, 0, vw, vh);
        GLES20.glClearColor(0, 0, 0, 1);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

        GLES20.glUseProgram(prog);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, tex);
        GLES20.glUniformMatrix4fv(uTexMat, 1, false, texMat, 0);
        GLES20.glUniform1f(uTexAspect, texW / (float) texH);
        GLES20.glUniform1f(uScale, scale);
        GLES20.glUniform1f(uK1, k1);
        GLES20.glUniform1f(uK2, k2);
        GLES20.glUniform1f(uCalib, calib ? 1f : 0f);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, quad);

        float eyeW = vw / 2f, eyeH = vh;
        float ptx, pty, cy, cxL, cxR;
        if (qr == null) {
            // ручной режим: единица = половина высоты глаза, центр сдвигается ползунком
            ptx = pty = 2f / eyeH;
            cy = eyeH / 2f;
            cxL = eyeW * (0.5f + ipd);
            cxR = eyeW * (0.5f - ipd);
        } else {
            // режим QR: физические размеры из профиля линз
            float mppx = 0.0254f / xdpi, mppy = 0.0254f / ydpi;   // метров на пиксель
            ptx = mppx / qr[0] * fix;
            pty = mppy / qr[0] * fix;
            float ipdPx = qr[1] / mppx;
            cxL = eyeW - ipdPx / 2f;
            cxR = ipdPx / 2f;
            float trayPx = qr[2] / mppy;
            int align = (int) qr[3];
            cy = align == 0 ? trayPx : (align == 2 ? eyeH - trayPx : eyeH / 2f);
        }
        GLES20.glUniform2f(uEyeSize, eyeW, eyeH);
        GLES20.glUniform2f(uPxToTan, ptx, pty);

        eye(0, (int) eyeW, cxL, cy);
        eye(vw - (int) eyeW, (int) eyeW, cxR, cy);
    }

    private void eye(int x, int w, float cx, float cy) {
        GLES20.glViewport(x, 0, w, vh);
        GLES20.glUniform2f(uCenter, cx, cy);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    void setIpd(float v) { ipd = v; }

    void release() {
        if (surface != null) surface.release();
        if (st != null) st.release();
    }

    private static int link(String vs, String fs) {
        int v = compile(GLES20.GL_VERTEX_SHADER, vs);
        int f = compile(GLES20.GL_FRAGMENT_SHADER, fs);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, v);
        GLES20.glAttachShader(p, f);
        GLES20.glLinkProgram(p);
        return p;
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        return s;
    }
}
