package course.http;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.StringJoiner;

public class QueryUri {
    public static URI build(String url, Map<String, String> params) {
        StringJoiner query = new StringJoiner("&", url + "?", "");
        for (Map.Entry<String, String> param : params.entrySet()) {
            query.add(encode(param.getKey()) + "=" + encode(param.getValue()));
        }
        return URI.create(query.toString());
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
