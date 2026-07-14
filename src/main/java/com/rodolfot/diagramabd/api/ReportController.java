package com.rodolfot.diagramabd.api;

import com.rodolfot.diagramabd.diff.DiffService;
import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import com.rodolfot.diagramabd.report.DiffReportService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports/diff")
public class ReportController {

    private final DiffService diffService;
    private final DiffReportService reportService;

    public ReportController(DiffService diffService, DiffReportService reportService) {
        this.diffService = diffService;
        this.reportService = reportService;
    }

    /** format = text | html | json */
    @GetMapping
    public ResponseEntity<?> diffReport(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam(defaultValue = "text") String format) {

        SchemaDiff diff = diffService.compare(from, to);
        return switch (format.toLowerCase()) {
            case "html" -> ResponseEntity.ok().contentType(MediaType.TEXT_HTML)
                    .body(reportService.toHtml(diff));
            case "json" -> ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(diff);
            default -> ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                    .body(reportService.toText(diff));
        };
    }
}
