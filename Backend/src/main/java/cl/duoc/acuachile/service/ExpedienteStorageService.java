package cl.duoc.acuachile.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ExpedienteStorageService {

    private static final long MAX_BYTES = 5L * 1024L * 1024L; // 5 MB
    private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of(
            "pdf", "doc", "docx", "txt", "png", "jpg", "jpeg", "webp"
    );

    private final Path rootDir;

    public ExpedienteStorageService(@Value("${app.storage.cv-dir:./storage/cvs}") String baseDir) {
        this.rootDir = Paths.get(baseDir).toAbsolutePath().normalize();
    }

    public String crearCarpetaExpediente(String nombreCompleto, Long postulacionId) throws IOException {
        Files.createDirectories(rootDir);
        String slug = Normalizer.normalize(nombreCompleto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (slug.isBlank()) slug = "postulante";

        String codigo = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String carpetaNombre = slug + "_POST" + postulacionId + "_" + codigo;

        Path carpetaPath = rootDir.resolve(carpetaNombre).normalize();
        if (!carpetaPath.startsWith(rootDir)) {
            throw new SecurityException("Ruta de carpeta inválida.");
        }
        Files.createDirectories(carpetaPath);
        return carpetaNombre;
    }

    public String guardarDocumento(String carpetaNombre, String prefijo, MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo adjunto está vacío.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El archivo supera el tamaño máximo permitido (5 MB).");
        }

        String original = archivo.getOriginalFilename() != null ? archivo.getOriginalFilename() : "documento.pdf";
        String ext = "";
        int dot = original.lastIndexOf('.');
        if (dot >= 0 && dot < original.length() - 1) {
            ext = original.substring(dot + 1).toLowerCase(Locale.ROOT);
        }
        if (!EXTENSIONES_PERMITIDAS.contains(ext)) {
            throw new IllegalArgumentException("Formato de archivo no permitido: ." + ext);
        }

        Path carpetaPath = rootDir.resolve(carpetaNombre).normalize();
        Files.createDirectories(carpetaPath);

        String nombreFinal = prefijo + "_" + System.currentTimeMillis() + "." + ext;
        Path destino = carpetaPath.resolve(nombreFinal).normalize();
        if (!destino.startsWith(carpetaPath)) {
            throw new SecurityException("Intento de path traversal detectado.");
        }

        Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);
        return destino.toString();
    }

    public Resource cargarRecurso(String rutaArchivo) {
        if (rutaArchivo == null || rutaArchivo.isBlank()) {
            throw new IllegalArgumentException("No existe documento registrado para este tipo.");
        }
        try {
            Path archivoPath = Paths.get(rutaArchivo).toAbsolutePath().normalize();
            if (!archivoPath.startsWith(rootDir)) {
                throw new SecurityException("Acceso denegado fuera del directorio privado.");
            }
            Resource resource = new UrlResource(archivoPath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalArgumentException("El archivo no está disponible en el almacenamiento.");
            }
            return resource;
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo persistido.", e);
        }
    }
}
