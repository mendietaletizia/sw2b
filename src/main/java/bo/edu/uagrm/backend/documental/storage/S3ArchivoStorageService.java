package bo.edu.uagrm.backend.documental.storage;

import bo.edu.uagrm.backend.exception.BadRequestException;
import java.io.IOException;
import java.net.URI;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public class S3ArchivoStorageService implements ArchivoStorageService {

    private final StorageProperties properties;
    private volatile S3Client s3Client;

    public S3ArchivoStorageService(StorageProperties properties) {
        this.properties = properties;
    }

    @Override
    public StoredFileInfo guardarArchivo(String politicaId, String tramiteId, String documentoId, int version, MultipartFile file) throws IOException {
        validarConfiguracion();
        String original = file.getOriginalFilename() == null ? "archivo" : file.getOriginalFilename();
        String nombreGuardado = UUID.randomUUID() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String ruta = construirRuta(politicaId, tramiteId, documentoId, version, nombreGuardado);
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(properties.getS3Bucket())
                    .key(ruta)
                    .contentType(file.getContentType())
                    .build();
            client().putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            return new StoredFileInfo(nombreGuardado, ruta, StorageProviderType.S3, buildS3Uri(ruta));
        } catch (S3Exception ex) {
            throw new IOException("No se pudo guardar el archivo en AWS S3: " + ex.awsErrorDetails().errorMessage(), ex);
        } catch (Exception ex) {
            throw new IOException("No se pudo guardar el archivo en AWS S3. Verifique credenciales, bucket y región.", ex);
        }
    }

    @Override
    public Resource obtenerArchivo(String rutaArchivo) throws IOException {
        validarConfiguracion();
        try {
            ResponseBytes<?> bytes = client().getObjectAsBytes(GetObjectRequest.builder()
                    .bucket(properties.getS3Bucket())
                    .key(normalizeRuta(rutaArchivo))
                    .build());
            return new ByteArrayResource(bytes.asByteArray()) {
                @Override
                public String getFilename() {
                    String key = normalizeRuta(rutaArchivo);
                    int idx = key.lastIndexOf('/');
                    return idx >= 0 ? key.substring(idx + 1) : key;
                }
            };
        } catch (NoSuchKeyException ex) {
            throw new IOException("Archivo no encontrado en AWS S3.", ex);
        } catch (S3Exception ex) {
            throw new IOException("No se pudo descargar el archivo desde AWS S3: " + ex.awsErrorDetails().errorMessage(), ex);
        } catch (Exception ex) {
            throw new IOException("No se pudo descargar el archivo desde AWS S3. Verifique credenciales, bucket y región.", ex);
        }
    }

    @Override
    public void eliminarArchivo(String rutaArchivo) throws IOException {
        validarConfiguracion();
        try {
            client().deleteObject(DeleteObjectRequest.builder()
                    .bucket(properties.getS3Bucket())
                    .key(normalizeRuta(rutaArchivo))
                    .build());
        } catch (S3Exception ex) {
            throw new IOException("No se pudo eliminar el archivo de AWS S3: " + ex.awsErrorDetails().errorMessage(), ex);
        } catch (Exception ex) {
            throw new IOException("No se pudo eliminar el archivo en AWS S3. Verifique credenciales, bucket y región.", ex);
        }
    }

    @Override
    public String construirRuta(String politicaId, String tramiteId, String documentoId, int version, String nombreGuardado) {
        String prefix = normalizePrefix(properties.getS3Prefix());
        return prefix
                + "politicas/" + politicaId
                + "/tramites/" + tramiteId
                + "/documentos/" + documentoId
                + "/v" + version
                + "/" + nombreGuardado;
    }

    public boolean isConfigured() {
        return properties.isS3Configured();
    }

    private S3Client client() {
        if (s3Client == null) {
            synchronized (this) {
                if (s3Client == null) {
                    s3Client = S3Client.builder()
                            .region(Region.of(properties.getAwsRegion()))
                            .credentialsProvider(DefaultCredentialsProvider.create())
                            .build();
                }
            }
        }
        return s3Client;
    }

    private void validarConfiguracion() {
        if (!isConfigured()) {
            throw new BadRequestException("AWS S3 no está configurado correctamente. Complete bucket y región, o use storage.provider=local.");
        }
    }

    private String buildS3Uri(String ruta) {
        return URI.create("s3://" + properties.getS3Bucket() + "/" + normalizeRuta(ruta)).toString();
    }

    private String normalizeRuta(String ruta) {
        String cleaned = ruta == null ? "" : ruta.replace('\\', '/');
        if (cleaned.startsWith("s3://")) {
            int idx = cleaned.indexOf('/', 5);
            return idx >= 0 ? cleaned.substring(idx + 1) : "";
        }
        return cleaned;
    }

    private String normalizePrefix(String prefix) {
        if (!StringUtils.hasText(prefix)) {
            return "";
        }
        String normalized = prefix.trim().replace('\\', '/');
        if (!normalized.endsWith("/")) {
            normalized += "/";
        }
        return normalized;
    }
}
