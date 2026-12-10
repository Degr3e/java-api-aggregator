package course.source;

import course.model.Measurement;
import java.io.IOException;

public interface Source {
    Measurement fetch() throws IOException, InterruptedException;
}
