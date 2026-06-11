package bo.edu.uagrm.backend.reportes.controller;

import bo.edu.uagrm.backend.reportes.dto.ReporteTramitesRequest;
import bo.edu.uagrm.backend.reportes.dto.ReporteTramitesResponse;
import bo.edu.uagrm.backend.reportes.service.ReporteService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @PostMapping("/tramites")
    public ReporteTramitesResponse tramites(@RequestBody ReporteTramitesRequest request) {
        return reporteService.generarReporte(request);
    }

    @PostMapping(value = "/tramites/csv", produces = "text/csv")
    public ResponseEntity<String> tramitesCsv(@RequestBody ReporteTramitesRequest request) {
        String csv = reporteService.generarCsv(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte-tramites.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
