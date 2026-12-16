package cl.duoc.acuachile.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class CvStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024; // 5 MB
    private static final List<String> EXTENSIONES_PERMITIDAS = List.of(
            ".pdf", ".doc", ".docx", ".png", ".jpg", ".jpeg"
    );

    private final Path raizAlmacenamiento;

    public CvStorageService(@Value("${app.storage.cv-dir:./storage/cvs}") String cvDir) {
        this.raizAlmacenamiento = Paths.get(cvDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.raizAlmacenamiento);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo inicializar el directorio de CVs.", e);
        }
    }

    public record ResultadoAlmacenamiento(
            String carpetaIdentificador,
            String rutaArchivo,
            String nombreOriginal
    ) {}

    public ResultadoAlmacenamiento guardarCv(String nombrePostulante, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debes adjuntar un archivo de CV.");
        }

        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El archivo de CV supera el límite permitido de 5 MB.");
        }

        String nombreOriginal = archivo.getOriginalFilename() != null
                ? Paths.get(archivo.getOriginalFilename()).getFileName().toString()
                : "cv_adjunto";

        String extension = obtenerExtension(nombreOriginal).toLowerCase();
        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Formato de CV no permitido (" + extension + "). Usa PDF, DOC, DOCX, PNG o JPG."
            );
        }

        String slugNombre = normalizarSlug(nombrePostulante);
        String identificadorUnico = UUID.randomUUID().toString().substring(0, 8);
        String nombreCarpeta = slugNombre + "_" + identificadorUnico;

        Path carpetaDestino = raizAlmacenamiento.resolve(nombreCarpeta).normalize();
        if (!carpetaDestino.startsWith(raizAlmacenamiento)) {
            throw new IllegalArgumentException("Ruta de carpeta inválida.");
        }

        try {
            Files.createDirectories(carpetaDestino);
            String nombreSeguroArchivo = "cv_" + identificadorUnico + extension;
            Path archivoDestino = carpetaDestino.resolve(nombreSeguroArchivo);
            Files.copy(archivo.getInputStream(), archivoDestino, StandardCopyOption.REPLACE_EXISTING);

            return new ResultadoAlmacenamiento(
                    nombreCarpeta,
                    archivoDestino.toString(),
                    nombreOriginal
            );
        } catch (IOException e) {
            throw new IllegalStateException("Error al guardar el archivo de CV en el almacenamiento.", e);
        }
    }

    public ResultadoAlmacenamiento guardarEnCarpetaExistente(
            String carpetaIdentificador,
            String nombrePostulante,
            String prefijoDocumento,
            MultipartFile archivo
    ) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debes adjuntar un archivo válido.");
        }
        if (archivo.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El archivo supera el límite permitido de 5 MB.");
        }

        String nombreOriginal = archivo.getOriginalFilename() != null
                ? Paths.get(archivo.getOriginalFilename()).getFileName().toString()
                : prefijoDocumento + "_adjunto";

        String extension = obtenerExtension(nombreOriginal).toLowerCase();
        if (!EXTENSIONES_PERMITIDAS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Formato no permitido (" + extension + "). Usa PDF, DOC, DOCX, TXT, PNG o JPG."
            );
        }

        String carpetaFinal = (carpetaIdentificador != null && !carpetaIdentificador.isBlank())
                ? carpetaIdentificador
                : normalizarSlug(nombrePostulante) + "_" + UUID.randomUUID().toString().substring(0, 8);

        Path carpetaDestino = raizAlmacenamiento.resolve(carpetaFinal).normalize();
        if (!carpetaDestino.startsWith(raizAlmacenamiento)) {
            throw new IllegalArgumentException("Ruta de carpeta inválida.");
        }

        try {
            Files.createDirectories(carpetaDestino);
            String sufijo = UUID.randomUUID().toString().substring(0, 6);
            String nombreSeguroArchivo = prefijoDocumento + "_" + sufijo + extension;
            Path archivoDestino = carpetaDestino.resolve(nombreSeguroArchivo);
            Files.copy(archivo.getInputStream(), archivoDestino, StandardCopyOption.REPLACE_EXISTING);

            return new ResultadoAlmacenamiento(
                    carpetaFinal,
                    archivoDestino.toString(),
                    nombreOriginal
            );
        } catch (IOException e) {
            throw new IllegalStateException("Error al guardar el documento en la carpeta del postulante.", e);
        }
    }

    public Resource cargarComoRecurso(String rutaArchivo) {
        if (rutaArchivo == null || rutaArchivo.isBlank()) {
            throw new NoSuchElementException("El postulante no tiene un CV registrado.");
        }

        try {
            Path archivoPath = Paths.get(rutaArchivo).toAbsolutePath().normalize();
            if (!archivoPath.startsWith(raizAlmacenamiento)) {
                throw new IllegalArgumentException("Acceso a ruta no autorizada.");
            }
            if (!Files.exists(archivoPath) || !Files.isReadable(archivoPath)) {
                throw new NoSuchElementException("Archivo de CV no encontrado en el almacenamiento.");
            }
            return new UrlResource(archivoPath.toUri());
        } catch (MalformedURLException e) {
            throw new IllegalStateException("No se pudo leer el archivo de CV.", e);
        }
    }

    private String obtenerExtension(String nombreArchivo) {
        int punto = nombreArchivo.lastIndexOf('.');
        return punto >= 0 ? nombreArchivo.substring(punto) : "";
    }

    private String normalizarSlug(String texto) {
        if (texto == null || texto.isBlank()) {
            return "postulante";
        }
        return texto
                .toLowerCase()
                .replaceAll("[áàäâ]", "a")
                .replaceAll("[éèëê]", "e")
                .replaceAll("[íìïî]", "i")
                .replaceAll("[óòöô]", "o")
                .replaceAll("[úùüû]", "u")
                .replaceAll("ñ", "n")
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }
}


