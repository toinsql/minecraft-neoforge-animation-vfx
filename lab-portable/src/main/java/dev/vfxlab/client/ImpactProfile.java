package dev.vfxlab.client;

final class ImpactProfile {
    static final double LENS_LIFE = 5.0;

    private ImpactProfile() {}

    static double edgeFlash(double age) {
        if (age < 0 || age >= 2.5) return 0;
        if (age < 0.25) return 0.32 + 0.68 * age / 0.25;
        double remaining = (2.5 - age) / 2.25;
        return remaining * remaining;
    }

    static double kick(double age) {
        if (age < 0 || age >= LENS_LIFE) return 0;
        double fade = 1 - age / LENS_LIFE;
        return fade * fade * Math.cos(age * 3.0);
    }

    static double scale(double age) {
        if (age < 0 || age >= 2.25) return 1;
        if (age < 0.55) return 0.52 + 1.10 * age / 0.55;
        double remaining = (2.25 - age) / 1.70;
        return 1 + 0.62 * remaining * remaining;
    }
}
