package io.github.margantcovka.tvlauncher.projectos.focus;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Alvo de ajuste em três alturas. Só lê a posição, sem comandos de motor ou rede. */
public final class TargetActivity extends Activity {
    private final FocusPlan plan = new FocusPlan();
    private static final String[] NAMES = {"Topo", "Centro", "Base"};
    private SharedPreferences prefs;
    private Pattern pattern;
    private int current = -1, saved = -1;
    private boolean confirmed, checking = true, geometry = false;
    private ScheduledExecutorService reader;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("lens", MODE_PRIVATE);
        saved = prefs.getInt("saved", -1);
        pattern = new Pattern();
        setContentView(pattern);
        immersive();
    }

    @Override protected void onResume() {
        super.onResume();
        final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
        reader = worker;
        worker.scheduleWithFixedDelay(() -> {
            final int value = readPosition();
            runOnUiThread(() -> {
                if (reader == worker && (current != value || checking)) {
                    current = value;
                    checking = false;
                    confirmed = false;
                    refresh();
                }
            });
        }, 0, 400, TimeUnit.MILLISECONDS);
    }

    private static int readPosition() {
        try (BufferedReader file = new BufferedReader(new FileReader("/sys/devices/platform/motor0/motor_step"))) {
            String value = file.readLine();
            return value == null ? -1 : Integer.parseInt(value.trim());
        } catch (IOException | RuntimeException e) { return -1; }
    }

    @Override protected void onPause() {
        if (reader != null) reader.shutdownNow();
        reader = null;
        checking = true;
        super.onPause();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) immersive();
    }

    @SuppressWarnings("deprecation")
    private void immersive() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.systemBars());
            }
        } else getWindow().getDecorView().setSystemUiVisibility(5894);
    }

    private void refresh() {
        pattern.setContentDescription("ProjectOS Foco. " + position() + ". " +
            (geometry ? "Mapa de cantos. Setas laterais para voltar." : instruction()));
        pattern.invalidate();
    }

    private String position() {
        if (checking) return "Lendo posição…";
        return current < 0 ? "Sem leitura do motor" : "Posição  " + current;
    }

    private String instruction() {
        if (current < 0) return "Ajuste com F+ e F− até separar as linhas nas três alturas.";
        if (confirmed) return "Posição " + saved + " salva neste aparelho. Voltar para sair.";
        if (plan.zone == 3) {
            int ideal = plan.compromise();
            return "Equilíbrio sugerido  " + ideal + "     ·     " +
                (current == ideal ? "Confira as três faixas e pressione OK para salvar."
                    : "Aproxime com F+ ou F−. OK salva a posição atual.");
        }
        if (plan.zone == 0 && saved >= 0 && plan.marks[0] < 0) {
            return "Referência salva  " + saved + "     ·     Ajuste o topo com F+ ou F− e marque com OK.";
        }
        return "Ajuste " + (plan.zone == 2 ? "a base" : plan.zone == 1 ? "o centro" : "o topo") +
            " com F+ ou F−. Quando as linhas estiverem nítidas, pressione OK.";
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.KEYCODE_SHIFT_LEFT) return true;
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                geometry = !geometry;
                refresh();
            }
            return true;
        }
        if (geometry) return super.dispatchKeyEvent(e);
        boolean ok = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        if (!ok && key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN &&
            key != KeyEvent.KEYCODE_MENU) return super.dispatchKeyEvent(e);
        if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() != 0) return true;
        confirmed = false;
        if (key == KeyEvent.KEYCODE_MENU) plan.clear();
        else if (!ok) {
            plan.zone = Math.max(0, Math.min(plan.ready() ? 3 : 2,
                plan.zone + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1)));
        } else if (reader != null) {
            final ScheduledExecutorService worker = reader;
            final int previous = current, zone = plan.zone;
            // Uma nova leitura evita gravar a posição antiga logo após uma tecla de foco.
            worker.execute(() -> {
                int now = readPosition();
                runOnUiThread(() -> {
                    if (reader != worker || zone != plan.zone || now < 0) return;
                    if (now != previous || current != now) { current = now; refresh(); return; }
                    if (zone < 3) plan.record(now);
                    else {
                        saved = now;
                        prefs.edit().putInt("saved", saved).apply();
                        confirmed = true;
                    }
                    refresh();
                });
            });
        }
        refresh();
        return true;
    }

    private final class Pattern extends View {
        private final Paint ink = new Paint();
        private final Paint type = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int gold = 0xFFFFD39A, white = 0xFFF6F8FF, muted = 0xFFAFBDD1;

        Pattern() {
            super(TargetActivity.this);
            type.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }

        private void text(Canvas c, String s, int x, int y, int size, int color, Paint.Align align) {
            type.setTextSize(size);
            type.setColor(color);
            type.setTextAlign(align);
            c.drawText(s, x, y, type);
        }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(0xFF090F19);
            float scale = Math.min(getWidth() / 1280f, getHeight() / 720f);
            int token = c.save();
            c.translate((getWidth() - 1280 * scale) / 2, (getHeight() - 720 * scale) / 2);
            c.scale(scale, scale);
            if (geometry) {
                drawMap(c);
                c.restoreToCount(token);
                return;
            }
            text(c, "ProjectOS", 44, 49, 29, white, Paint.Align.LEFT);
            text(c, "Foco óptico", 211, 49, 24, gold, Paint.Align.LEFT);
            text(c, saved >= 0 ? "Salva  " + saved : "Calibração em três alturas",
                 640, 47, 21, muted, Paint.Align.CENTER);
            text(c, position(), 1235, 49, 26, white, Paint.Align.RIGHT);
            for (int i = 0; i < 3; i++) {
                boolean active = plan.zone == i || plan.zone == 3 || current < 0;
                int y = 76 + 178 * i;
                ink.setColor(active ? 0xFF463927 : 0xFF182333);
                c.drawRoundRect(39, y, 1241, y + 166, 16, 16, ink);
                if (active) {
                    ink.setColor(gold);
                    c.drawRoundRect(39, y + 29, 44, y + 137, 3, 3, ink);
                }
                text(c, NAMES[i], 108, y + 75, 23, active ? gold : muted, Paint.Align.CENTER);
                text(c, plan.marks[i] < 0 ? "—" : String.valueOf(plan.marks[i]), 108, y + 108,
                    25, white, Paint.Align.CENTER);
                for (int j = 0; j < 3; j++) module(c, 178 + j * 354, y + 11);
            }
            text(c, instruction(), 640, 650, 23, white, Paint.Align.CENTER);
            text(c, "← →  Mapa de cantos      ·      ↑ ↓  Faixa      ·      Menu  Recomeçar      ·      Voltar  Sair",
                 640, 689, 18, muted, Paint.Align.CENTER);
            c.restoreToCount(token);
        }

        // As amostras são idênticas. Alterar o mapa nunca grava zoom ou trapézio.
        private void drawMap(Canvas c) {
            ink.setColor(0xFF485565);
            for (int x = 0; x < 1280; x += 80) c.drawRect(x, 0, x + 1, 720, ink);
            for (int y = 0; y < 720; y += 80) c.drawRect(0, y, 1280, y + 1, ink);
            ink.setColor(0xFFFFD39A);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(2);
            c.drawRect(3, 3, 1277, 717, ink);
            c.drawRect(16, 16, 1264, 704, ink);
            ink.setStyle(Paint.Style.FILL);
            for (int row = 0; row < 3; row++) {
                int y = 28 + row * 266;
                for (int col = 0; col < 3; col++) {
                    int x = 32 + col * 448;
                    ink.setColor(0xFF090F19);
                    c.drawRect(x, y, x + 320, y + 132, ink);
                    ink.setColor(white);
                    ink.setStyle(Paint.Style.STROKE);
                    ink.setStrokeWidth(3);
                    c.drawCircle(x + 66, y + 66, 58, ink);
                    ink.setStyle(Paint.Style.FILL);
                    c.drawRect(x + 34, y + 65, x + 98, y + 67, ink);
                    c.drawRect(x + 65, y + 34, x + 67, y + 98, ink);
                    text(c, "E 8 H 3 M", x + 223, y + 40, 30, white, Paint.Align.CENTER);
                    text(c, "E 8 H 3 M", x + 223, y + 72, 20, white, Paint.Align.CENTER);
                    for (int group = 0; group < 3; group++) {
                        int w = 2 << group;
                        for (int dx = 0; dx < 48; dx += 2 * w) {
                            int left = x + 142 + 56 * group + dx;
                            c.drawRect(left, y + 84, left + w, y + 119, ink);
                        }
                    }
                }
            }
            ink.setColor(0xFF090F19);
            c.drawRoundRect(268, 191, 1012, 249, 14, 14, ink);
            c.drawRoundRect(232, 470, 1048, 528, 14, 14, ink);
            text(c, "Mapa de cantos    ·    Compare os círculos e a moldura", 640, 228, 23, gold, Paint.Align.CENTER);
            text(c, "As letras e as barras são iguais nas nove áreas.    ← →  Foco", 640, 506, 22, white, Paint.Align.CENTER);
        }

        private void module(Canvas c, int x, int y) {
            ink.setColor(0xFFFFFFFF);
            c.drawRect(x, y, x + 340, y + 144, ink);
            ink.setColor(0xFF000000);
            for (int i = 0; i < 3; i++) {
                int w = 2 << i, left = x + 54 + i * 84;
                for (int d = 0; d < 64; d += 2 * w) {
                    c.drawRect(left + d, y + 4, left + d + w, y + 68, ink);
                    c.drawRect(left, y + 76 + d, left + 64, y + 76 + d + w, ink);
                }
            }
            for (int i = 0; i < 17; i++) for (int j = i % 2; j < 5; j += 2) {
                int left = x + 4 + j * 8, top = y + 4 + i * 8;
                c.drawRect(left, top, left + 8, top + 8, ink);
                c.drawRect(left + 292, top, left + 300, top + 8, ink);
            }
        }
    }
}
