package bo.edu.uagrm.backend.tramite.controller;

import bo.edu.uagrm.backend.tramite.dto.TramiteAvanzarRequest;
import bo.edu.uagrm.backend.tramite.dto.TramiteDetalleResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteResponse;
import bo.edu.uagrm.backend.tramite.service.TramiteService;
import bo.edu.uagrm.backend.exception.BadRequestException;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@RestController
@RequestMapping("/api/funcionario/tramites")
public class TramiteFuncionarioController {

    private final TramiteService tramiteService;

    public TramiteFuncionarioController(TramiteService tramiteService) {
        this.tramiteService = tramiteService;
    }

    @GetMapping("/{tramiteId}")
    public TramiteDetalleResponse obtenerDetalle(
            @PathVariable String tramiteId,
            @RequestParam(required = false) String usuarioId
    ) {
        return tramiteService.obtenerDetalleFuncionario(tramiteId, usuarioId);
    }

    @PostMapping("/{tramiteId}/avanzar")
    public TramiteResponse avanzar(@PathVariable String tramiteId, @Valid @RequestBody TramiteAvanzarRequest request) {
        return tramiteService.avanzarDesdeActividad(tramiteId, request);
    }

    /**
     * CU15: reintentar evaluación de DECISION (si el trámite quedó detenido en un nodo de decisión).
     */
    @PostMapping("/{tramiteId}/evaluar-decision")
    public TramiteResponse evaluarDecision(
            @PathVariable String tramiteId,
            @RequestParam("usuarioId") String usuarioId
    ) {
        return tramiteService.evaluarDecision(tramiteId, usuarioId);
    }

    @PostMapping(value = "/{tramiteId}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TramiteResponse subirAdjunto(
            @PathVariable String tramiteId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("usuarioId") String usuarioId
    ) throws IOException {
        if (file.isEmpty()) {
            throw new BadRequestException("Archivo vacío");
        }

        String uploadsDir = "uploads";
        Files.createDirectories(Path.of(uploadsDir));

        String safeName = UUID.randomUUID() + "_" + (file.getOriginalFilename() == null ? "archivo" : file.getOriginalFilename());
        Path target = Path.of(uploadsDir).resolve(safeName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return tramiteService.agregarAdjuntoFuncionario(
                tramiteId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize(),
                target.toString(),
                usuarioId
        );
    }
}

