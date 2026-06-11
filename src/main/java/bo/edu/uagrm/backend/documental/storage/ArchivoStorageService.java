package bo.edu.uagrm.backend.documental.storage;

import java.io.IOException;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface ArchivoStorageService {
    StoredFileInfo guardarArchivo(String politicaId, String tramiteId, String documentoId, int version, MultipartFile file) throws IOException;
    Resource obtenerArchivo(String rutaArchivo) throws IOException;
    void eliminarArchivo(String rutaArchivo) throws IOException;
    String construirRuta(String politicaId, String tramiteId, String documentoId, int version, String nombreGuardado);
}
