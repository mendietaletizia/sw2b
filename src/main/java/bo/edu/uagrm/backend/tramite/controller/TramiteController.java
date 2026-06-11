package bo.edu.uagrm.backend.tramite.controller;

import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.tramite.dto.TramiteCreateRequest;
import bo.edu.uagrm.backend.tramite.dto.TramiteDetalleResponse;
import bo.edu.uagrm.backend.tramite.dto.TramiteResponse;
import bo.edu.uagrm.backend.tramite.service.TramiteService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/cliente/tramites")
public class TramiteController {

    private final TramiteService tramiteService;

    public TramiteController(TramiteService tramiteService) {
        this.tramiteService = tramiteService;
    }

    @PostMapping
    public ResponseEntity<TramiteResponse> crear(@Valid @RequestBody TramiteCreateRequest request) {
        TramiteResponse creado = tramiteService.crearTramite(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @GetMapping
    public List<TramiteResponse> listarPorCliente(@RequestParam String clienteId) {
        return tramiteService.listarPorCliente(clienteId);
    }

    @GetMapping("/{tramiteId}")
    public TramiteDetalleResponse obtenerDetalle(
            @PathVariable String tramiteId,
            @RequestParam(required = false) String clienteId
    ) {
        return tramiteService.obtenerDetalleCliente(tramiteId, clienteId);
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

        return tramiteService.agregarAdjunto(
                tramiteId,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize(),
                target.toString(),
                usuarioId
        );
    }
}

