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

    private static final String FS =
            "#extension GL_OES_EGL_image_external : require\n" +
            "precision highp float;\n" +
            "varying vec2 vUV;\n" +
            "uniform samplerExternalOES uTex;\n" +
            "uniform mat4 uTexMat;\n" +
            "uniform float uShift, uEyeAspect, uTexAspect, uScale, uK1, uK2;\n" +
            "void main(){\n" +
            "  vec2 p = vec2((vUV.x - 0.5 - uShift) * 2.0 * uEyeAspect, (vUV.y - 0.5) * 2.0);\n" +
            "  float r2 = dot(p,p);\n" +
            "  float f = 1.0 + uK1*r2 + uK2*r2*r2;\n" +
            "  vec2 q = p * f;\n" +
            "  vec2 uv = vec2(q.x/(uTexAspect*uScale), q.y/uScale)*0.5 + 0.5;\n" +
            "  if (uv.x<0.0 || uv.x>1.0 || uv.y<0.0 || uv.y>1.0) { gl_FragColor = vec4(0.0,0.0,0.0,1.0); return; }\n" +
            "  gl_FragColor = texture2D(uTex, (uTexMat*vec4(uv,0.0,1.0)).xy);\n" +
            "}\n";

    private final int texW, texH;
    private final float scale, ipd, k1, k2;
    private final Callback cb;

    private int prog, tex, aPos, uTexMat, uShift, uEyeAspect, uTexAspect, uScale, uK1, uK2;
    private SurfaceTexture st;
    private Surface surface;
    private final float[] texMat = new float[16];
    private final Object lock = new Object();
    private boolean newFrame;
    private int vw = 1, vh = 1;
    private FloatBuffer quad;

    StereoRenderer(int texW, int texH, float scale, float ipd, float k1, float k2, Callback cb) {
        this.texW = texW; this.texH = texH;
        this.scale = scale; this.ipd = ipd; this.k1 = k1; this.k2 = k2;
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
        uShift = GLES20.glGetUniformLocation(prog, "uShift");
        uEyeAspect = GLES20.glGetUniformLocation(prog, "uEyeAspect");
        uTexAspect = GLES20.glGetUniformLocation(prog, "uTexAspect");
        uScale = GLES20.glGetUniformLocation(prog, "uScale");
        uK1 = GLES20.glGetUniformLocation(prog, "uK1");
        uK2 = GLES20.glGetUniformLocation(prog, "uK2");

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
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, quad);

        int eyeW = vw / 2;
        eye(0, eyeW, ipd);            // левый глаз
        eye(vw - eyeW, eyeW, -ipd);   // правый глаз
    }

    private void eye(int x, int w, float shift) {
        GLES20.glViewport(x, 0, w, vh);
        GLES20.glUniform1f(uShift, shift);
        GLES20.glUniform1f(uEyeAspect, w / (float) vh);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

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
