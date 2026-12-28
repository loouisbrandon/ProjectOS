package io.github.margantcovka.tvlauncher.projectos.focus;

import java.util.Arrays;

/** Posições escolhidas pelo observador. Não há medição óptica neste cálculo. */
final class FocusPlan {
    final int[] marks = {-1, -1, -1};
    int zone = 0;

    void record(int position) {
        if (position < 0 || zone == 3) return;
        marks[zone] = position;
        if (ready()) zone = 3;
        else for (int n = 1; n <= 3; n++) {
            int next = (zone + n) % 3;
            if (marks[next] < 0) { zone = next; break; }
        }
    }

    void clear() {
        Arrays.fill(marks, -1);
        zone = 0;
    }

    boolean ready() {
        return marks[0] >= 0 && marks[1] >= 0 && marks[2] >= 0;
    }

    int compromise() {
        if (!ready()) return -1;
        int lo = Math.min(marks[0], Math.min(marks[1], marks[2]));
        int hi = Math.max(marks[0], Math.max(marks[1], marks[2]));
        // Menor desvio máximo em passos. Em empate, prefere a posição mais perto do centro.
        int middle = lo + (hi - lo) / 2;
        return middle + ((hi - lo) % 2 != 0 && marks[1] > middle ? 1 : 0);
    }
}
