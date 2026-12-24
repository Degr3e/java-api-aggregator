package course.config;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("polling")
public record PollingProperties(int n, int t, String format, String mode, String file,
                                Map<String, List<Map<String, String>>> sources) {
}
