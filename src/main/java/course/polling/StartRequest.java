package course.polling;

import java.util.List;
import java.util.Map;

public record StartRequest(Integer n, Integer t, String format, String mode, List<String> sources,
                           Map<String, List<Map<String, String>>> params) {
}
