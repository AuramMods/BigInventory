package dev.auram.biginventory.client;

final class CapacityFade {
    private static final long DURATION_MS = 1_000;
    private static final double DECAY_RATE = 5;
    private static final double END_DECAY = Math.exp(-DECAY_RATE);
    private boolean showing;
    private long startTime;
    private double startOpacity;

    double update(boolean show, long now) {
        double opacity = opacityAt(now);
        if (showing != show) {
            startOpacity = opacity;
            startTime = now;
            showing = show;
        }
        return opacity;
    }

    void reset() {
        showing = false;
        startOpacity = 0;
    }

    private double opacityAt(long now) {
        double target = showing ? 1 : 0;
        if (startOpacity == target || now - startTime >= DURATION_MS) return target;
        double progress = Math.max(0, (now - startTime) / (double) DURATION_MS);
        double eased = -Math.expm1(-DECAY_RATE * progress) / (1 - END_DECAY);
        return startOpacity + (target - startOpacity) * eased;
    }
}
