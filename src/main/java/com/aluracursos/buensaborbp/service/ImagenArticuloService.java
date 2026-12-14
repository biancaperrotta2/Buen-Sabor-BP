package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.dto.ImagenArticuloResponse;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import com.aluracursos.buensaborbp.entity.ImagenArticulo;


public interface ImagenArticuloService extends BaseService<ImagenArticulo, Long> {
    
    ImagenArticuloResponse subirImagen(MultipartFile file);

    void eliminarImagen(Long id);
}