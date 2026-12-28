package io.github.margantcovka.tvlauncher.projectos.focus;

public final class FocusPlanTest {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        FocusPlan plan = new FocusPlan();
        plan.record(-1);
        check(plan.zone == 0 && !plan.ready() && plan.compromise() == -1);
        plan.zone = 2;
        plan.record(500);
        check(plan.zone == 0 && plan.marks[2] == 500);
        plan.record(432);
        plan.record(477);
        check(plan.ready() && plan.zone == 3 && plan.compromise() == 466);
        plan.record(0);
        check(plan.compromise() == 466);
        plan.zone = 0;
        plan.record(450);
        check(plan.compromise() == 475);
        plan.clear();
        check(!plan.ready() && plan.zone == 0 && plan.compromise() == -1);
        int count = 0;
        for (int a = 400; a <= 425; a++) for (int b = 400; b <= 425; b++) for (int c = 400; c <= 425; c++) {
            plan.clear();
            plan.record(a);
            plan.record(b);
            plan.record(c);
            int best = plan.compromise();
            int lo = Math.min(a, Math.min(b, c)), hi = Math.max(a, Math.max(b, c));
            check(best >= lo && best <= hi);
            check(Math.max(hi - best, best - lo) == (hi - lo + 1) / 2);
            if ((hi - lo) % 2 == 1)
                check(Math.abs(best - b) <= Math.abs(hi + lo - best - b));
            count++;
        }
        System.out.println("OK • " + count + " combinações e edição, falta de leitura e reinício.");
    }
}
