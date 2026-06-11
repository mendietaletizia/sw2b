package bo.edu.uagrm.backend.documental.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public class LocalArchivoStorageService implements ArchivoStorageService {

    private final Path root;

    public LocalArchivoStorageService(StorageProperties properties) {
        this.root = Path.of(properties.getLocalBasePath());
    }

    @Override
    public StoredFileInfo guardarArchivo(String politicaId, String tramiteId, String documentoId, int version, MultipartFile file) throws IOException {
        Files.createDirectories(root);
        String original = file.getOriginalFilename() == null ? "archivo" : file.getOriginalFilename();
        String nombreGuardado = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String rutaRelativa = construirRuta(politicaId, tramiteId, documentoId, version, nombreGuardado);
        Path destino = root.resolve(rutaRelativa);
        Files.createDirectories(destino.getParent());
        Files.copy(file.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);
        return new StoredFileInfo(nombreGuardado, rutaRelativa, StorageProviderType.LOCAL, null);
    }

    @Override
    public Resource obtenerArchivo(String rutaArchivo) {
        return new FileSystemResource(root.resolve(rutaArchivo));
    }

    @Override
    public void eliminarArchivo(String rutaArchivo) throws IOException {
        Files.deleteIfExists(root.resolve(rutaArchivo));
    }

    @Override
    public String construirRuta(String politicaId, String tramiteId, String documentoId, int version, String nombreGuardado) {
        return Path.of("politicas", politicaId, "tramites", tramiteId, "documentos", documentoId, "v" + version, nombreGuardado).toString();
    }
}
