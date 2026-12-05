package dev.vfxlab.client;

final class StormCutTiming {
    static final int SWEEP_LIFE = 10;
    static final int RETURN_LIFE = 9;

    private StormCutTiming() {}

    static double head(double age) {
        return Math.clamp(0.39 + age * 0.25, 0, 1);
    }

    static double tail(double age, int life) {
        double t = Math.clamp((age - 3) / (life - 3), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double opacity(double age, int life) {
        return Math.pow(Math.clamp((life - age) / (life - 2.5), 0, 1), 1.25);
    }

    static double edge(double u, double tail, double head) {
        return Math.clamp((head - u) * 12, 0, 1)
                * (tail == 0 ? 1 : Math.clamp((u - tail) * 12, 0, 1));
    }
}
