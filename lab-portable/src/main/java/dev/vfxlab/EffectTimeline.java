package dev.vfxlab;

import java.util.Locale;

public enum EffectTimeline {
    PULSE(0, 8, 8, 20),
    FIELD(6, 25, 43, 64),
    ECLIPSE(22, 42, 105, 144);

    public final int launch;
    public final int impact;
    public final int decay;
    public final int end;

    EffectTimeline(int launch, int impact, int decay, int end) {
        this.launch = launch;
        this.impact = impact;
        this.decay = decay;
        this.end = end;
    }

    public String path() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean expired(long age) {
        return age >= end;
    }

    public static double progress(double age, int from, int to) {
        return Math.clamp((age - from) / (to - from), 0.0, 1.0);
    }

    public static boolean crosses(long previousAge, long age, int cue) {
        return previousAge < cue && age >= cue;
    }

    public boolean shouldPlayImpact(long previousAge, long age) {
        return crosses(previousAge, age, impact) && age <= impact + 3;
    }
}
