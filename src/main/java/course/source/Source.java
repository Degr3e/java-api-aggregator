package course.source;

import course.model.Measurement;
import java.io.IOException;
import java.util.Map;

public interface Source {
    String name();

    Measurement fetch(Map<String, String> params) throws IOException, InterruptedException;
}
