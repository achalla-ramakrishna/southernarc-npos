package farerules.dedup.web;

import farerules.dedup.CheckReport;
import farerules.dedup.DuplicateAudit;
import farerules.dedup.FareRule;
import farerules.dedup.FareRuleService;
import farerules.dedup.FareRuleService.ImportResult;
import farerules.dedup.FareRuleService.Strategy;
import farerules.dedup.Finding;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.bson.Document;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * CRUD writes are checked one row at a time. Uploads (JSON array body, or a CSV/JSON file as
 * multipart field "file") can be checked without writing, or imported. A rejected CRUD write
 * returns 409 (422 for an invalid rule) with the findings; see {@link ApiExceptionHandler}.
 */
@RestController
@RequestMapping("/api/fare-rules")
class FareRuleController {

    private final FareRuleService service;
    private final DuplicateAudit audit;
    private final BatchReader reader;

    FareRuleController(FareRuleService service, DuplicateAudit audit, BatchReader reader) {
        this.service = service;
        this.audit = audit;
        this.reader = reader;
    }

    // --- CRUD -----------------------------------------------------------------------------

    @PostMapping
    ResponseEntity<Map<String, String>> create(@RequestBody FareRule rule) {
        String id = service.create(rule);
        return ResponseEntity.created(URI.create("/api/fare-rules/" + id)).body(Map.of("id", id));
    }

    @GetMapping("/{id}")
    ResponseEntity<FareRule> get(@PathVariable String id) {
        return ResponseEntity.of(service.get(id));
    }

    @PutMapping("/{id}")
    ResponseEntity<Void> update(@PathVariable String id, @RequestBody FareRule rule) {
        return service.update(id, rule) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable String id) {
        return service.deactivate(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    /** Dry run for one rule, e.g. to validate a form before saving. 200 either way. */
    @PostMapping("/check")
    Map<String, Object> checkOne(@RequestBody FareRule rule,
                                 @RequestParam(required = false) String excludeId) {
        return service.checkOne(rule, excludeId)
                .<Map<String, Object>>map(f -> Map.of("duplicate", true, "finding", f))
                .orElse(Map.of("duplicate", false));
    }

    // --- Uploads --------------------------------------------------------------------------

    @PostMapping(path = "/batch/check", consumes = MediaType.APPLICATION_JSON_VALUE)
    CheckReport checkBatch(@RequestBody List<FareRule> rules,
                           @RequestParam(defaultValue = "QUERY") Strategy strategy) {
        return service.checkBatch(rules, strategy);
    }

    @PostMapping(path = "/batch/check", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    CheckReport checkFile(@RequestPart("file") MultipartFile file,
                          @RequestParam(defaultValue = "QUERY") Strategy strategy) {
        return service.checkBatch(reader.read(file), strategy);
    }

    @PostMapping(path = "/batch/import", consumes = MediaType.APPLICATION_JSON_VALUE)
    ImportResult importBatch(@RequestBody List<FareRule> rules,
                             @RequestParam(defaultValue = "QUERY") Strategy strategy) {
        return service.importBatch(rules, strategy);
    }

    @PostMapping(path = "/batch/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ImportResult importFile(@RequestPart("file") MultipartFile file,
                            @RequestParam(defaultValue = "QUERY") Strategy strategy) {
        return service.importBatch(reader.read(file), strategy);
    }

    // --- Audit ----------------------------------------------------------------------------

    /** Duplicates already stored. Returned as MongoDB Extended JSON. */
    @GetMapping(path = "/audit", produces = MediaType.APPLICATION_JSON_VALUE)
    String audit() {
        return "[" + String.join(",", audit.run().stream().map(Document::toJson).toList()) + "]";
    }

    static Finding.Type firstType(List<Finding> findings) {
        return findings.get(0).type();
    }
}
