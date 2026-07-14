package com.rodolfot.diagramabd.api;

import com.rodolfot.diagramabd.diff.DiffService;
import com.rodolfot.diagramabd.domain.diff.SchemaDiff;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/snapshots/compare")
public class DiffController {

    private final DiffService diffService;

    public DiffController(DiffService diffService) {
        this.diffService = diffService;
    }

    /** snapshot A vs snapshot B. */
    @GetMapping
    public SchemaDiff compare(@RequestParam String from, @RequestParam String to) {
        return diffService.compare(from, to);
    }

    /** baseline persistida vs banco vivo. */
    @GetMapping("/live")
    public SchemaDiff compareLive(@RequestParam String baseline,
                                  @RequestParam(required = false) String schema) {
        return diffService.compareLive(baseline, schema);
    }
}
