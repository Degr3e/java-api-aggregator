package course.model;

import java.time.Instant;

public record Measurement(String source, String name, double value, String unit, Instant fetchedAt) {
}
