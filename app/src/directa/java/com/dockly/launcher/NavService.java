package com.dockly.launcher;

import android.accessibilityservice.AccessibilityService;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/**
 * OPCIONAL y solo en la versión directa. Para equipos sin botones de Atrás/Inicio (TV box, tablets
 * sin barra): dibuja sobre cualquier app un punto pequeño en el borde derecho y dos bordes sensibles
 * (derecha y abajo). Tocar el punto, o deslizar desde esos bordes hacia dentro, abre un abanico circular
 * con Atrás, Inicio, Recientes, Volumen + y Volumen −. No lee ni guarda lo que hay en pantalla.
 */
public class NavService extends AccessibilityService {
    static final String PREF = "navFloat";
    static final long AUTO_CLOSE_MS = 6000;

    final Handler h = new Handler(Looper.getMainLooper());
    WindowManager wm;
    View dot, edgeRight, edgeBottom;
    MenuView menu;
    float d;

    final Runnable autoClose = this::closeMenu;

    final SharedPreferences.OnSharedPreferenceChangeListener prefListener = (p, key) -> {
        if (PREF.equals(key)) {
            if (p.getBoolean(PREF, false)) { showHandles(); keepAlive(); } else { removeAll(); stopForeground(true); disableSelf(); }
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        d = getResources().getDisplayMetrics().density;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        SharedPreferences prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(prefListener);
        if (prefs.getBoolean(PREF, false)) { showHandles(); keepAlive(); }
    }

    /** En equipos con poca RAM (TV box de 1 GB) el sistema mata el proceso al abrir otra app y su gestor de
     *  segundo plano no deja relanzar el servicio. Un aviso mínimo en primer plano evita que lo maten. */
    void keepAlive() {
        try {
            android.app.Notification.Builder b;
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                nm.createNotificationChannel(new android.app.NotificationChannel("nav", "Botones flotantes", android.app.NotificationManager.IMPORTANCE_MIN));
                b = new android.app.Notification.Builder(this, "nav");
            } else {
                b = new android.app.Notification.Builder(this).setPriority(android.app.Notification.PRIORITY_MIN);
            }
            b.setSmallIcon(getApplicationInfo().icon).setContentTitle("Dockly Home").setContentText("Botones flotantes activos").setOngoing(true);
            startForeground(4711, b.build());
        } catch (Exception ignored) { }
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
    @Override public boolean onUnbind(Intent i) {
        getSharedPreferences("launcher", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(prefListener);
        removeAll();
        return super.onUnbind(i);
    }

    int dp(float v) { return Math.round(v * d); }

    WindowManager.LayoutParams lp(int w, int hh, int gravity) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, hh,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        return p;
    }

    void showHandles() {
        if (dot != null) return;
        // punto visible en el borde derecho, a media altura
        dot = new View(this) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c) {
                p.setStyle(Paint.Style.FILL); p.setColor(0x99000000);
                c.drawCircle(getWidth() - dp(14), getHeight() / 2f, dp(10), p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f)); p.setColor(0xAAFFFFFF);
                c.drawCircle(getWidth() - dp(14), getHeight() / 2f, dp(10), p);
                p.setStyle(Paint.Style.FILL); p.setColor(0xEEFFFFFF);
                c.drawCircle(getWidth() - dp(14), getHeight() / 2f, dp(6), p);
            }
            @Override public boolean onTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    int[] loc = new int[2]; getLocationOnScreen(loc);
                    openMenu(loc[0] + getWidth() - dp(14), loc[1] + getHeight() / 2f);
                    return true;
                }
                return true;
            }
        };
        wm.addView(dot, lp(dp(44), dp(64), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        // bordes finos sensibles al deslizamiento hacia dentro
        edgeRight = edge(true);
        edgeBottom = edge(false);
        wm.addView(edgeRight, lp(dp(12), dp(360), Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        wm.addView(edgeBottom, lp(dp(520), dp(12), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    }

    View edge(final boolean right) {
        return new View(this) {
            float x0, y0; boolean fired;
            @Override public boolean onTouchEvent(MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: x0 = e.getRawX(); y0 = e.getRawY(); fired = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (fired) return true;
                        float dx = x0 - e.getRawX(), dy = y0 - e.getRawY();   // positivo = hacia dentro
                        if ((right && dx > dp(40)) || (!right && dy > dp(40))) { fired = true; openMenu(x0, y0); }
                        return true;
                    default: return true;
                }
            }
        };
    }

    void removeAll() {
        h.removeCallbacks(autoClose);
        closeMenu();
        for (View v : new View[]{dot, edgeRight, edgeBottom}) if (v != null) try { wm.removeView(v); } catch (Exception ignored) { }
        dot = edgeRight = edgeBottom = null;
    }

    void openMenu(float ax, float ay) {
        if (menu != null) return;
        menu = new MenuView(this, ax, ay);
        wm.addView(menu, lp(-1, -1, Gravity.TOP | Gravity.LEFT));
        menu.animate(true);
        h.removeCallbacks(autoClose); h.postDelayed(autoClose, AUTO_CLOSE_MS);
    }

    void closeMenu() {
        h.removeCallbacks(autoClose);
        if (menu == null) return;
        try { wm.removeView(menu); } catch (Exception ignored) { }
        menu = null;
    }

    void act(int id) {
        switch (id) {
            case 0: performGlobalAction(GLOBAL_ACTION_BACK); closeMenu(); break;
            case 1: performGlobalAction(GLOBAL_ACTION_HOME); closeMenu(); break;
            case 2: performGlobalAction(GLOBAL_ACTION_RECENTS); closeMenu(); break;
            case 3: case 4:
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, id == 3 ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                h.removeCallbacks(autoClose); h.postDelayed(autoClose, AUTO_CLOSE_MS);
                break;
        }
    }

    /** Pantalla completa transparente: oscurece un poco y dibuja el abanico circular de botones. */
    final class MenuView extends View {
        static final int N = 5;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float ax, ay, prog; int pressed = -1;
        final float[] bx = new float[N], by = new float[N];
        final float R, B;

        MenuView(Context c, float ax0, float ay0) {
            super(c);
            R = dp(98); B = dp(28);
            int w = getResources().getDisplayMetrics().widthPixels, hh = getResources().getDisplayMetrics().heightPixels;
            // el ancla se mantiene lejos de las esquinas para que el abanico quepa en pantalla
            ax = Math.max(dp(130), Math.min(w - dp(30), ax0));
            ay = Math.max(dp(130), Math.min(hh - dp(30), ay0));
            if (ax0 > w - dp(60)) ax = w - dp(34);          // desde el borde derecho: abanico hacia la izquierda
            double base = Math.atan2(hh / 2.0 - ay, w / 2.0 - ax);
            for (int i = 0; i < N; i++) {
                double a = base + Math.toRadians(-80 + 40 * i);
                bx[i] = (float) (ax + R * Math.cos(a)); by[i] = (float) (ay + R * Math.sin(a));
            }
        }

        void animate(boolean in) {
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(180);
            va.addUpdateListener(a -> { prog = (float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }

        @Override protected void onDraw(Canvas c) {
            c.drawColor((int) (0x55 * prog) << 24);
            for (int i = 0; i < N; i++) {
                float x = ax + (bx[i] - ax) * prog, y = ay + (by[i] - ay) * prog;
                p.setStyle(Paint.Style.FILL); p.setColor(i == pressed ? 0xEE3A78C8 : 0xDD1E2A3A);
                c.drawCircle(x, y, B, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f)); p.setColor(0x66FFFFFF);
                c.drawCircle(x, y, B, p);
                glyph(c, i, x, y);
            }
        }

        void glyph(Canvas c, int i, float x, float y) {
            p.setColor(Color_WHITE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeWidth(dp(2.6f)); p.setStyle(Paint.Style.STROKE);
            float s = dp(11);
            Path path = new Path();
            if (i == 0) {                                   // Atrás: flecha a la izquierda
                path.moveTo(x + s * 0.4f, y - s); path.lineTo(x - s * 0.7f, y); path.lineTo(x + s * 0.4f, y + s);
                c.drawPath(path, p);
            } else if (i == 1) {                            // Inicio: casita
                path.moveTo(x - s, y); path.lineTo(x, y - s); path.lineTo(x + s, y);
                path.moveTo(x - s * 0.7f, y - s * 0.1f); path.lineTo(x - s * 0.7f, y + s * 0.9f);
                path.lineTo(x + s * 0.7f, y + s * 0.9f); path.lineTo(x + s * 0.7f, y - s * 0.1f);
                c.drawPath(path, p);
            } else if (i == 2) {                            // Recientes: cuadrado redondeado
                c.drawRoundRect(new RectF(x - s * 0.9f, y - s * 0.9f, x + s * 0.9f, y + s * 0.9f), s * 0.3f, s * 0.3f, p);
            } else {                                        // Volumen: altavoz y + / −
                p.setStyle(Paint.Style.FILL);
                path.moveTo(x - s * 1.1f, y - s * 0.35f); path.lineTo(x - s * 0.5f, y - s * 0.35f);
                path.lineTo(x + s * 0.1f, y - s * 0.9f); path.lineTo(x + s * 0.1f, y + s * 0.9f);
                path.lineTo(x - s * 0.5f, y + s * 0.35f); path.lineTo(x - s * 1.1f, y + s * 0.35f); path.close();
                c.drawPath(path, p);
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(x + s * 0.55f, y, x + s * 1.2f, y, p);
                if (i == 3) c.drawLine(x + s * 0.875f, y - s * 0.33f, x + s * 0.875f, y + s * 0.33f, p);
            }
        }

        int hit(float x, float y) {
            for (int i = 0; i < N; i++) {
                float dx = x - bx[i], dy = y - by[i];
                if (dx * dx + dy * dy <= (B * 1.15f) * (B * 1.15f)) return i;
            }
            return -1;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: case MotionEvent.ACTION_MOVE:
                    pressed = hit(e.getX(), e.getY()); invalidate(); return true;
                case MotionEvent.ACTION_UP:
                    int id = hit(e.getX(), e.getY()); pressed = -1;
                    if (id >= 0) act(id); else closeMenu();
                    return true;
                case MotionEvent.ACTION_CANCEL: pressed = -1; invalidate(); return true;
            }
            return true;
        }
    }

    static final int Color_WHITE = 0xFFFFFFFF;
}
