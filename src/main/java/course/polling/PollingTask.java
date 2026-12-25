package course.polling;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record PollingTask(String source, Map<String, String> params) {
    @Override
    public String toString() {
        List<String> words = new ArrayList<>();
        words.add(source);
        for (Map.Entry<String, String> param : params.entrySet()) {
            words.add(param.getKey() + "=" + param.getValue());
        }
        return String.join(" ", words);
    }
}
