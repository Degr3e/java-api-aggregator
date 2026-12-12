package course.model;

import java.time.Instant;

public record Measurement(String source, String name, double value, String unit, Instant fetchedAt) {
    public Measurement {
        if (source == null || source.isBlank() || name == null || name.isBlank()
                || unit == null || unit.isBlank() || !Double.isFinite(value) || fetchedAt == null) {
            throw new IllegalArgumentException("Invalid measurement");
        }
    }
}
