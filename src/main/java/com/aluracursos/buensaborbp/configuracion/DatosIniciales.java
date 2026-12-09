package com.aluracursos.buensaborbp.configuracion;

import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

// Carga src/main/resources/datos-iniciales.sql cuando el sistema arranca con la base VACÍA
// (ningún usuario cargado): así quien clona el proyecto tiene el catálogo, la sucursal y las
// cuentas de prueba sin cargar nada a mano. Corre después de que Hibernate crea las tablas
// (ddl-auto=update). Con una base que ya tiene datos no hace nada.
// Se apaga con app.datos-iniciales.habilitado=false (lo hace el perfil h2 de los tests).
@Component
public class DatosIniciales implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository usuarioRepository;
    private final DataSource dataSource;
    private final boolean habilitado;

    public DatosIniciales(UsuarioRepository usuarioRepository, DataSource dataSource,
                          @Value("${app.datos-iniciales.habilitado:true}") boolean habilitado) {
        this.usuarioRepository = usuarioRepository;
        this.dataSource = dataSource;
        this.habilitado = habilitado;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitado || usuarioRepository.count() > 0) {
            return;
        }
        log.info("Base vacía: cargando los datos iniciales (catálogo, sucursal y cuentas de prueba)...");
        ResourceDatabasePopulator script = new ResourceDatabasePopulator(new ClassPathResource("datos-iniciales.sql"));
        script.setSqlScriptEncoding("UTF-8");
        script.execute(dataSource);
        log.info("Datos iniciales cargados. Ingresá con admin@elbuensabor.com (ver README).");
    }
}
