package bo.edu.uagrm.backend.documental.service;

import bo.edu.uagrm.backend.administracion.repository.RolRepository;
import bo.edu.uagrm.backend.administracion.repository.UsuarioRepository;
import bo.edu.uagrm.backend.documental.dto.*;
import bo.edu.uagrm.backend.documental.model.*;
import bo.edu.uagrm.backend.documental.repository.ComentarioDocumentoRepository;
import bo.edu.uagrm.backend.documental.repository.DocumentoTramiteRepository;
import bo.edu.uagrm.backend.documental.repository.HistorialDocumentoRepository;
import bo.edu.uagrm.backend.documental.repository.VersionDocumentoRepository;
import bo.edu.uagrm.backend.documental.storage.ArchivoStorageResolver;
import bo.edu.uagrm.backend.documental.storage.StoredFileInfo;
import bo.edu.uagrm.backend.documental.storage.StorageProviderType;
import bo.edu.uagrm.backend.exception.BadRequestException;
import bo.edu.uagrm.backend.exception.NotFoundException;
import bo.edu.uagrm.backend.model.Rol;
import bo.edu.uagrm.backend.model.Usuario;
import bo.edu.uagrm.backend.tramite.model.Tramite;
import bo.edu.uagrm.backend.tramite.repository.TramiteRepository;
import bo.edu.uagrm.backend.workflow.task.repository.TareaRepository;
import java.io.IOException;
import java.util.List;
import org.bson.types.ObjectId;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentoService {

    private static final long MAX_SIZE = 10L * 1024L * 1024L;
    private static final List<String> EXT_PERMITIDAS = List.of("pdf", "doc", "docx", "xls", "xlsx", "png", "jpg", "jpeg");

    private final DocumentoTramiteRepository documentoRepository;
    private final VersionDocumentoRepository versionRepository;
    private final ComentarioDocumentoRepository comentarioRepository;
    private final HistorialDocumentoRepository historialRepository;
    private final TramiteRepository tramiteRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final TareaRepository tareaRepository;
    private final ArchivoStorageResolver storageResolver;

    public DocumentoService(
            DocumentoTramiteRepository documentoRepository,
            VersionDocumentoRepository versionRepository,
            ComentarioDocumentoRepository comentarioRepository,
            HistorialDocumentoRepository historialRepository,
            TramiteRepository tramiteRepository,
            UsuarioRepository usuarioRepository,
            RolRepository rolRepository,
            TareaRepository tareaRepository,
            ArchivoStorageResolver storageResolver
    ) {
        this.documentoRepository = documentoRepository;
        this.versionRepository = versionRepository;
        this.comentarioRepository = comentarioRepository;
        this.historialRepository = historialRepository;
        this.tramiteRepository = tramiteRepository;
        this.usuarioRepository = usuarioRepository;
        this.rolRepository = rolRepository;
        this.tareaRepository = tareaRepository;
        this.storageResolver = storageResolver;
    }

    public DocumentoResponse subirDocumento(String tramiteId, MultipartFile file, String usuarioId, String observacion) throws IOException {
        Tramite tramite = obtenerTramite(tramiteId);
        Usuario usuario = obtenerUsuario(usuarioId);
        validarAccesoTramite(tramite, usuario);
        validarArchivo(file);

        documentoRepository.findByTramiteIdAndNombreOriginalIgnoreCaseAndEstadoNot(tramiteId, nombreOriginal(file), EstadoDocumento.ELIMINADO)
                .ifPresent(doc -> { throw new BadRequestException("Ya existe un documento activo con ese nombre. Sube una nueva versión."); });

        String documentoId = new ObjectId().toHexString();
        StoredFileInfo stored = storageResolver.storageConfigurado().guardarArchivo(tramite.getPoliticaId(), tramiteId, documentoId, 1, file);
        DocumentoTramite documento = new DocumentoTramite(
                tramiteId,
                tramite.getPoliticaId(),
                nombreOriginal(file),
                stored.nombreGuardado(),
                contentType(file),
                extension(file),
                file.getSize(),
                stored.rutaArchivo(),
                stored.proveedorStorage(),
                stored.urlArchivo(),
                usuario.getId(),
                usuario.getNombre(),
                textoOpcional(observacion)
        );
        documento.setId(documentoId);
        DocumentoTramite saved = documentoRepository.save(documento);
        versionRepository.save(new VersionDocumento(
                saved.getId(),
                1,
                saved.getNombreGuardado(),
                saved.getRutaArchivo(),
                usuario.getId(),
                usuario.getNombre(),
                textoOpcional(observacion),
                file.getSize(),
                contentType(file)
        ));
        registrarHistorial(saved, usuarioId, "DOCUMENTO_CREADO", "Se subió el documento " + saved.getNombreOriginal() + ".");
        return toResponse(saved);
    }

    public List<DocumentoResponse> listarPorTramite(String tramiteId, String usuarioId) {
        Tramite tramite = obtenerTramite(tramiteId);
        validarAccesoTramite(tramite, obtenerUsuario(usuarioId));
        return documentoRepository.findByTramiteIdOrderByFechaCargaDesc(tramiteId).stream()
                .filter(d -> d.getEstado() != EstadoDocumento.ELIMINADO)
                .map(this::toResponse)
                .toList();
    }

    public DocumentoResponse obtenerDetalle(String documentoId, String usuarioId) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), obtenerUsuario(usuarioId));
        return toResponse(documento);
    }

    public ResponseEntity<Resource> descargar(String documentoId, String usuarioId) throws IOException {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), obtenerUsuario(usuarioId));
        Resource resource = storageResolver.storageFor(proveedorDocumento(documento)).obtenerArchivo(documento.getRutaArchivo());
        if (resource == null || !resource.exists()) {
            throw new NotFoundException("Archivo físico no encontrado");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(documento.getTipoArchivo() == null ? "application/octet-stream" : documento.getTipoArchivo()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + documento.getNombreOriginal() + "\"")
                .body(resource);
    }

    public DocumentoResponse subirNuevaVersion(String documentoId, MultipartFile file, String usuarioId, String observacion) throws IOException {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        Usuario usuario = obtenerUsuario(usuarioId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), usuario);
        validarArchivo(file);

        StoredFileInfo stored = storageResolver.storageConfigurado().guardarArchivo(
                documento.getPoliticaId(),
                documento.getTramiteId(),
                documento.getId(),
                documento.getVersionActual() + 1,
                file
        );
        int nuevaVersion = documento.getVersionActual() + 1;
        documento.setVersionActual(nuevaVersion);
        documento.setNombreOriginal(nombreOriginal(file));
        documento.setNombreGuardado(stored.nombreGuardado());
        documento.setTipoArchivo(contentType(file));
        documento.setExtension(extension(file));
        documento.setTamanio(file.getSize());
        documento.setRutaArchivo(stored.rutaArchivo());
        documento.setProveedorStorage(stored.proveedorStorage());
        documento.setUrlArchivo(stored.urlArchivo());
        documento.setObservacion(textoOpcional(observacion));
        DocumentoTramite saved = documentoRepository.save(documento);

        versionRepository.save(new VersionDocumento(
                saved.getId(),
                nuevaVersion,
                saved.getNombreGuardado(),
                saved.getRutaArchivo(),
                usuario.getId(),
                usuario.getNombre(),
                textoOpcional(observacion),
                file.getSize(),
                contentType(file)
        ));
        registrarHistorial(saved, usuarioId, "VERSION_CREADA", "Se subió la versión " + nuevaVersion + " del documento.");
        return toResponse(saved);
    }

    public List<VersionDocumentoResponse> listarVersiones(String documentoId, String usuarioId) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), obtenerUsuario(usuarioId));
        return versionRepository.findByDocumentoIdOrderByNumeroVersionDesc(documentoId).stream()
                .map(v -> new VersionDocumentoResponse(v.getId(), v.getDocumentoId(), v.getNumeroVersion(), v.getNombreGuardado(),
                        v.getRutaArchivo(), v.getCargadoPorId(), v.getCargadoPorNombre(), v.getFechaVersion(),
                        v.getObservacion(), v.getTamanio(), v.getTipoArchivo()))
                .toList();
    }

    public ComentarioDocumentoResponse agregarComentario(String documentoId, ComentarioDocumentoRequest request) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        Usuario usuario = obtenerUsuario(request.usuarioId());
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), usuario);
        String comentario = textoObligatorio(request.comentario(), "El comentario es obligatorio.");
        ComentarioDocumento saved = comentarioRepository.save(new ComentarioDocumento(documentoId, usuario.getId(), usuario.getNombre(), comentario));
        registrarHistorial(documento, usuario.getId(), "COMENTARIO_AGREGADO", "Se agregó un comentario al documento.");
        return new ComentarioDocumentoResponse(saved.getId(), saved.getDocumentoId(), saved.getUsuarioId(), saved.getUsuarioNombre(), saved.getComentario(), saved.getFechaComentario());
    }

    public List<ComentarioDocumentoResponse> listarComentarios(String documentoId, String usuarioId) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), obtenerUsuario(usuarioId));
        return comentarioRepository.findByDocumentoIdOrderByFechaComentarioAsc(documentoId).stream()
                .map(c -> new ComentarioDocumentoResponse(c.getId(), c.getDocumentoId(), c.getUsuarioId(), c.getUsuarioNombre(), c.getComentario(), c.getFechaComentario()))
                .toList();
    }

    public DocumentoResponse validarDocumento(String documentoId, ValidarDocumentoRequest request) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        Usuario usuario = obtenerUsuario(request.usuarioId());
        if (!puedeValidar(usuario, obtenerTramite(documento.getTramiteId()))) {
            throw new BadRequestException("No tienes permiso para validar este documento.");
        }
        EstadoDocumento estado = parseEstado(request.estado());
        if (estado != EstadoDocumento.REVISADO && estado != EstadoDocumento.VALIDADO) {
            throw new BadRequestException("Solo se puede marcar como REVISADO o VALIDADO.");
        }
        documento.setEstado(estado);
        documento.setObservacion(textoOpcional(request.observacion()));
        DocumentoTramite saved = documentoRepository.save(documento);
        registrarHistorial(saved, usuario.getId(), "DOCUMENTO_" + estado.name(), "El documento quedó marcado como " + estado + ".");
        return toResponse(saved);
    }

    public void eliminarDocumento(String documentoId, String usuarioId) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        Usuario usuario = obtenerUsuario(usuarioId);
        if (!esAdmin(usuario) && !documento.getCargadoPorId().equals(usuarioId)) {
            throw new BadRequestException("No tienes permiso para eliminar este documento.");
        }
        documento.setEstado(EstadoDocumento.ELIMINADO);
        documentoRepository.save(documento);
        registrarHistorial(documento, usuarioId, "DOCUMENTO_ELIMINADO", "El documento fue marcado como eliminado.");
    }

    public List<HistorialDocumentoResponse> listarHistorial(String documentoId, String usuarioId) {
        DocumentoTramite documento = obtenerDocumento(documentoId);
        validarAccesoTramite(obtenerTramite(documento.getTramiteId()), obtenerUsuario(usuarioId));
        return historialRepository.findByDocumentoIdOrderByFechaDesc(documentoId).stream()
                .map(h -> new HistorialDocumentoResponse(h.getId(), h.getDocumentoId(), h.getTramiteId(), h.getUsuarioId(), h.getAccion(), h.getDescripcion(), h.getFecha()))
                .toList();
    }

    private DocumentoTramite obtenerDocumento(String documentoId) {
        return documentoRepository.findById(documentoId)
                .orElseThrow(() -> new NotFoundException("Documento no encontrado"));
    }

    private Tramite obtenerTramite(String tramiteId) {
        return tramiteRepository.findById(tramiteId)
                .orElseThrow(() -> new NotFoundException("Trámite no encontrado"));
    }

    private Usuario obtenerUsuario(String usuarioId) {
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new BadRequestException("El usuario es obligatorio.");
        }
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new BadRequestException("Usuario no encontrado"));
    }

    private void validarArchivo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No se puede subir un archivo vacío.");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BadRequestException("El archivo supera el máximo de 10 MB.");
        }
        String ext = extension(file);
        if (!EXT_PERMITIDAS.contains(ext)) {
            throw new BadRequestException("Solo se permiten documentos PDF, Word, Excel o imágenes.");
        }
    }

    private void validarAccesoTramite(Tramite tramite, Usuario usuario) {
        if (esAdmin(usuario)) {
            return;
        }
        if (esCliente(usuario) && usuario.getId().equals(tramite.getClienteId())) {
            return;
        }
        boolean asignado = tareaRepository.findByTramiteId(tramite.getId()).stream()
                .anyMatch(t -> usuario.getId().equals(t.getAsignadoUsuarioId()));
        if (asignado) {
            return;
        }
        throw new BadRequestException("No tienes permiso para acceder a los documentos de este trámite.");
    }

    private boolean puedeValidar(Usuario usuario, Tramite tramite) {
        return esAdmin(usuario) || tareaRepository.findByTramiteId(tramite.getId()).stream()
                .anyMatch(t -> usuario.getId().equals(t.getAsignadoUsuarioId()));
    }

    private boolean esAdmin(Usuario usuario) {
        return nombreRol(usuario).equalsIgnoreCase("ADMIN") || nombreRol(usuario).equalsIgnoreCase("ADMINISTRADOR");
    }

    private boolean esCliente(Usuario usuario) {
        return nombreRol(usuario).equalsIgnoreCase("CLIENTE");
    }

    private String nombreRol(Usuario usuario) {
        Rol rol = rolRepository.findById(usuario.getRolId())
                .orElseThrow(() -> new BadRequestException("Rol no encontrado"));
        return rol.getNombre() == null ? "" : rol.getNombre().trim();
    }

    private String nombreOriginal(MultipartFile file) {
        return file.getOriginalFilename() == null ? "archivo" : file.getOriginalFilename();
    }

    private String contentType(MultipartFile file) {
        return file.getContentType() == null ? "application/octet-stream" : file.getContentType();
    }

    private String extension(MultipartFile file) {
        String nombre = nombreOriginal(file);
        int idx = nombre.lastIndexOf('.');
        return idx >= 0 ? nombre.substring(idx + 1).toLowerCase() : "";
    }

    private void registrarHistorial(DocumentoTramite documento, String usuarioId, String accion, String descripcion) {
        historialRepository.save(new HistorialDocumento(documento.getId(), documento.getTramiteId(), usuarioId, accion, descripcion));
    }

    private StorageProviderType proveedorDocumento(DocumentoTramite documento) {
        return documento.getProveedorStorage() == null ? StorageProviderType.LOCAL : documento.getProveedorStorage();
    }

    private DocumentoResponse toResponse(DocumentoTramite d) {
        return new DocumentoResponse(d.getId(), d.getTramiteId(), d.getPoliticaId(), d.getNombreOriginal(), d.getNombreGuardado(),
                d.getTipoArchivo(), d.getExtension(), d.getTamanio(), d.getRutaArchivo(), d.getProveedorStorage(), d.getUrlArchivo(),
                d.getVersionActual(), d.getCargadoPorId(), d.getCargadoPorNombre(), d.getFechaCarga(), d.getEstado(), d.getObservacion());
    }

    private String textoObligatorio(String valor, String mensaje) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new BadRequestException(mensaje);
        }
        return valor.trim();
    }

    private String textoOpcional(String valor) {
        if (valor == null) return null;
        String t = valor.trim();
        return t.isEmpty() ? null : t;
    }

    private EstadoDocumento parseEstado(String estado) {
        try {
            return EstadoDocumento.valueOf((estado == null ? "" : estado.trim().toUpperCase()));
        } catch (Exception ex) {
            throw new BadRequestException("Estado documental inválido.");
        }
    }
}
