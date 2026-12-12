package course.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import course.model.Measurement;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public class JsonStorage implements FileStorage {
    private final ObjectMapper mapper;

    public JsonStorage(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Measurement> read(Path file) throws IOException {
        Measurement[] records = mapper.readValue(file.toFile(), Measurement[].class);
        if (records == null || Arrays.asList(records).contains(null)) {
            throw new IOException("Invalid JSON data");
        }
        return Arrays.asList(records);
    }

    @Override
    public void write(Path file, List<Measurement> records) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), records);
    }
}
