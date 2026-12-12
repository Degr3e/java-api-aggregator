package course.storage;

import course.model.Measurement;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;

public class CsvStorage implements FileStorage {
    private static final List<String> HEADER = List.of("source", "name", "value", "unit", "fetchedAt");

    @Override
    public List<Measurement> read(Path file) throws IOException {
        List<Measurement> records = new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(file);
             CSVParser parser = CSVFormat.DEFAULT.parse(reader)) {
            List<CSVRecord> rows = parser.getRecords();
            if (rows.isEmpty() || !rows.getFirst().toList().equals(HEADER)) {
                throw new IOException("Invalid CSV header");
            }
            for (int i = 1; i < rows.size(); i++) {
                CSVRecord row = rows.get(i);
                if (row.size() != HEADER.size()) {
                    throw new IOException("Invalid CSV row " + (i + 1));
                }
                records.add(new Measurement(row.get(0), row.get(1), Double.parseDouble(row.get(2)),
                        row.get(3), Instant.parse(row.get(4))));
            }
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new IOException("Invalid CSV data", e);
        } catch (java.io.UncheckedIOException e) {
            throw e.getCause();
        }
        return records;
    }

    @Override
    public void write(Path file, List<Measurement> records) throws IOException {
        try (Writer writer = Files.newBufferedWriter(file);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            printer.printRecord(HEADER);
            for (Measurement record : records) {
                printer.printRecord(record.source(), record.name(), record.value(), record.unit(), record.fetchedAt());
            }
        }
    }
}
