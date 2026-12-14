package com.aluracursos.buensaborbp.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    // Método para subir imagen
    public String subirImagen(MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo no puede estar vacío");
        }

        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(
                    archivo.getBytes(), 
                    ObjectUtils.asMap("resource_type", "image")
            );
            
            String url = resultado.get("secure_url").toString();
            log.info("Imagen subida exitosamente: {}", url);
            return url;
        } catch (IOException e) {
            log.error("Error al subir imagen a Cloudinary", e);
            throw new IOException("Error al subir la imagen: " + e.getMessage(), e);
        }
    }

    // Método para eliminar imagen
    public boolean eliminarImagen(String urlImagen) {
        if (urlImagen == null || urlImagen.isEmpty()) {
            log.warn("URL de imagen vacía o nula");
            return false;
        }

        try {
            String publicId = extraerPublicId(urlImagen);
            if (publicId == null) {
                log.warn("No se pudo extraer el public_id de la URL: {}", urlImagen);
                return false;
            }

            Map<?, ?> resultado = cloudinary.uploader().destroy(publicId, ObjectUtils.asMap("invalidate", true));
            String resultadoEliminacion = resultado.get("result").toString();
            
            boolean eliminado = "ok".equals(resultadoEliminacion);
            if (eliminado) {
                log.info("Imagen eliminada exitosamente: {}", publicId);
            } else {
                log.warn("No se pudo eliminar la imagen: {}", publicId);
            }
            
            return eliminado;
        } catch (Exception e) {
            log.error("Error al eliminar imagen de Cloudinary: {}", urlImagen, e);
            return false;
        }
    }

    private String extraerPublicId(String url) {
        try {
            int index = url.lastIndexOf("/");
            if (index == -1) {
                return null;
            }
            
            String publicIdConExtension = url.substring(index + 1);
            int puntoIndex = publicIdConExtension.lastIndexOf(".");
            if (puntoIndex != -1) {
                return publicIdConExtension.substring(0, puntoIndex);
            }
            
            return publicIdConExtension;
        } catch (Exception e) {
            log.error("Error al extraer public_id de la URL: {}", url, e);
            return null;
        }
    }
}
