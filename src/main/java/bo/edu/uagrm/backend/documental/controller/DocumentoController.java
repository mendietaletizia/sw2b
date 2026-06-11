package bo.edu.uagrm.backend.documental.controller;

import bo.edu.uagrm.backend.documental.dto.*;
import bo.edu.uagrm.backend.documental.service.DocumentoService;
import java.io.IOException;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class DocumentoController {

    private final DocumentoService documentoService;

    public DocumentoController(DocumentoService documentoService) {
        this.documentoService = documentoService;
    }

    @PostMapping("/api/tramites/{tramiteId}/documentos")
    public DocumentoResponse subirDocumento(
            @PathVariable String tramiteId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("usuarioId") String usuarioId,
            @RequestParam(value = "observacion", required = false) String observacion
    ) throws IOException {
        return documentoService.subirDocumento(tramiteId, file, usuarioId, observacion);
    }

    @GetMapping("/api/tramites/{tramiteId}/documentos")
    public List<DocumentoResponse> listarPorTramite(@PathVariable String tramiteId, @RequestParam String usuarioId) {
        return documentoService.listarPorTramite(tramiteId, usuarioId);
    }

    @GetMapping("/api/documentos/{documentoId}")
    public DocumentoResponse obtenerDetalle(@PathVariable String documentoId, @RequestParam String usuarioId) {
        return documentoService.obtenerDetalle(documentoId, usuarioId);
    }

    @GetMapping("/api/documentos/{documentoId}/descargar")
    public ResponseEntity<Resource> descargar(@PathVariable String documentoId, @RequestParam String usuarioId) throws IOException {
        return documentoService.descargar(documentoId, usuarioId);
    }

    @DeleteMapping("/api/documentos/{documentoId}")
    public ResponseEntity<Void> eliminar(@PathVariable String documentoId, @RequestParam String usuarioId) {
        documentoService.eliminarDocumento(documentoId, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/documentos/{documentoId}/versiones")
    public DocumentoResponse subirVersion(
            @PathVariable String documentoId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("usuarioId") String usuarioId,
            @RequestParam(value = "observacion", required = false) String observacion
    ) throws IOException {
        return documentoService.subirNuevaVersion(documentoId, file, usuarioId, observacion);
    }

    @GetMapping("/api/documentos/{documentoId}/versiones")
    public List<VersionDocumentoResponse> listarVersiones(@PathVariable String documentoId, @RequestParam String usuarioId) {
        return documentoService.listarVersiones(documentoId, usuarioId);
    }

    @PostMapping("/api/documentos/{documentoId}/comentarios")
    public ComentarioDocumentoResponse comentar(@PathVariable String documentoId, @RequestBody ComentarioDocumentoRequest request) {
        return documentoService.agregarComentario(documentoId, request);
    }

    @GetMapping("/api/documentos/{documentoId}/comentarios")
    public List<ComentarioDocumentoResponse> listarComentarios(@PathVariable String documentoId, @RequestParam String usuarioId) {
        return documentoService.listarComentarios(documentoId, usuarioId);
    }

    @PatchMapping("/api/documentos/{documentoId}/validar")
    public DocumentoResponse validar(@PathVariable String documentoId, @RequestBody ValidarDocumentoRequest request) {
        return documentoService.validarDocumento(documentoId, request);
    }

    @GetMapping("/api/documentos/{documentoId}/historial")
    public List<HistorialDocumentoResponse> listarHistorial(@PathVariable String documentoId, @RequestParam String usuarioId) {
        return documentoService.listarHistorial(documentoId, usuarioId);
    }
}
