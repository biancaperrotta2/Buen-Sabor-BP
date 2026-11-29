package com.aluracursos.buensaborbp.service;

import com.aluracursos.buensaborbp.entity.Empleado;
import com.aluracursos.buensaborbp.dto.EmpleadoBaseResponse;
import com.aluracursos.buensaborbp.dto.EmpleadoFullResponse;
import com.aluracursos.buensaborbp.dto.EmpleadoRequest;
import com.aluracursos.buensaborbp.dto.EmpleadoEdicionRequest;
import com.aluracursos.buensaborbp.entity.Enums.Rol;
import com.aluracursos.buensaborbp.infra.security.FirebaseUserMirrorService;
import com.aluracursos.buensaborbp.repository.UsuarioRepository;
import com.aluracursos.buensaborbp.dto.PageResponse;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import com.aluracursos.buensaborbp.repository.EmpleadoRepository;
import com.aluracursos.buensaborbp.mapper.EmpleadoMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;


@Service
public class EmpleadoServiceImpl extends BaseServiceImpl<Empleado, Long> implements EmpleadoService{

    private final EmpleadoRepository empleadoRepository;
    private final EmpleadoMapper empleadoMapper;
    private final PasswordEncoder passwordEncoder; 
    private final UsuarioRepository usuarioRepository;
    private final FirebaseUserMirrorService firebase;

    public EmpleadoServiceImpl(EmpleadoRepository empleadoRepository, EmpleadoMapper empleadoMapper, PasswordEncoder passwordEncoder,
                               UsuarioRepository usuarioRepository, FirebaseUserMirrorService firebase) {
        super(empleadoRepository);
        this.empleadoRepository = empleadoRepository;
        this.empleadoMapper = empleadoMapper;
        this.passwordEncoder = passwordEncoder; 
        this.usuarioRepository = usuarioRepository;
        this.firebase = firebase;
    }

    @Override
    @Transactional(readOnly = true)
    public EmpleadoBaseResponse buscarEmpleadoID(Long id) {
        Empleado empleado = empleadoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Empleado no encontrado"));
        return empleadoMapper.toBaseResponse(empleado);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmpleadoBaseResponse> mostrarEmpleados(String busqueda, Pageable pageable) {
        String filtro = busqueda != null ? busqueda.trim() : "";
        return PageResponse.de(empleadoRepository.buscar(filtro, pageable), empleadoMapper::toBaseResponse);
    }
    
    @Override
    @Transactional
    public EmpleadoFullResponse crearEmpleado(EmpleadoRequest request) {
        Empleado empleado = empleadoMapper.toEntity(request);
        
        empleado.setRol(request.rol()); 
        
        empleado.setPassword(passwordEncoder.encode(request.password()));
        return empleadoMapper.toFullResponse(empleadoRepository.save(empleado));
    }
    
    
    @Override
    @Transactional
    public EmpleadoFullResponse actualizarEmpleado(Long id, EmpleadoEdicionRequest request, Long idActual) {
        Empleado empleado = empleadoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Empleado no encontrado"));
        if (request.rol() == Rol.CLIENTE) {
            throw new IllegalArgumentException("Un empleado no puede tener el cargo Cliente");
        }
        // Si el admin se cambiara su propio cargo perdería el acceso a esta pantalla (y quizás no
        // quede ningún otro admin para devolvérselo).
        if (id.equals(idActual) && request.rol() != empleado.getRol()) {
            throw new IllegalArgumentException("No podés cambiar tu propio cargo");
        }
        String email = request.email().trim().toLowerCase();
        usuarioRepository.findByEmail(email)
                .filter(otro -> !otro.getId_usuario().equals(empleado.getId_usuario()))
                .ifPresent(otro -> {
                    throw new IllegalStateException("Ese email ya está en uso por otra cuenta");
                });
        // Si tuviera cuenta espejo en Firebase, se mantiene con el mismo email (si la rechaza, no se cambia nada).
        if (!email.equalsIgnoreCase(empleado.getEmail()) && empleado.getFirebaseUid() != null) {
            firebase.actualizarEmail(empleado.getFirebaseUid(), email);
        }
        empleado.setEmail(email);
        empleado.setTelefono(request.telefono().trim());
        empleado.setRol(request.rol());
        return empleadoMapper.toFullResponse(empleadoRepository.save(empleado));
    }
    
    
    @Override
    @Transactional
    public void desactivarEmpleado(Long id) {
        Empleado empleado = empleadoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Empleado no encontrado"));
        empleado.setActivo(false);
        empleadoRepository.save(empleado);
    }

    @Override
    @Transactional
    public void reactivarEmpleado(Long id) {
        Empleado empleado = empleadoRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Empleado no encontrado"));
        empleado.setActivo(true);
        empleadoRepository.save(empleado);
    }
}
