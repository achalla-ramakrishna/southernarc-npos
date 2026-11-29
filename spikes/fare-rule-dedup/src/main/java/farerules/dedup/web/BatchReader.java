package farerules.dedup.web;

import farerules.dedup.FareRule;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvSchema;

/**
 * Reads an uploaded file into rules. CSV needs a header row whose column names match the
 * JSON field names (ruleId, carrier, origin, ...). Row 0 in a report is the first data row,
 * which is line 2 of a CSV file.
 */
@Component
class BatchReader {

    private static final CsvMapper CSV = CsvMapper.builder().build();
    private static final CsvSchema HEADER = CsvSchema.emptySchema().withHeader();

    private final ObjectMapper json;

    BatchReader(ObjectMapper json) {
        this.json = json;
    }

    List<FareRule> read(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        try (InputStream in = file.getInputStream()) {
            if (name.endsWith(".csv") || "text/csv".equals(file.getContentType())) {
                try (var it = CSV.readerFor(FareRule.class).with(HEADER).<FareRule>readValues(in)) {
                    return it.readAll();
                }
            }
            return json.readValue(in, new TypeReference<List<FareRule>>() {});
        } catch (IOException | JacksonException e) {
            throw new BadUploadException("Could not read " + file.getOriginalFilename() + ": " + e.getMessage());
        }
    }

    static class BadUploadException extends RuntimeException {
        BadUploadException(String message) {
            super(message);
        }
    }
}
