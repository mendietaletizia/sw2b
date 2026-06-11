package bo.edu.uagrm.backend.metricas.controller;

import bo.edu.uagrm.backend.metricas.dto.DashboardMetricasResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorAreaResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorFuncionarioResponse;
import bo.edu.uagrm.backend.metricas.dto.IndicadorPoliticaResponse;
import bo.edu.uagrm.backend.metricas.service.MetricasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/metricas")
public class MetricasController {

    private final MetricasService metricasService;

    public MetricasController(MetricasService metricasService) {
        this.metricasService = metricasService;
    }

    @GetMapping("/dashboard")
    public DashboardMetricasResponse dashboard() {
        return metricasService.dashboard();
    }

    @GetMapping("/por-area")
    public List<IndicadorAreaResponse> porArea() {
        return metricasService.porArea();
    }

    @GetMapping("/por-politica")
    public List<IndicadorPoliticaResponse> porPolitica() {
        return metricasService.porPolitica();
    }

    @GetMapping("/por-funcionario")
    public List<IndicadorFuncionarioResponse> porFuncionario() {
        return metricasService.porFuncionario();
    }
}
