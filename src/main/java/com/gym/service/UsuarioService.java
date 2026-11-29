package com.gym.service;

import com.gym.dto.RegistroRequest;
import com.gym.dto.UsuarioRequest;
import com.gym.dto.UsuarioResponse;
import com.gym.entity.Membresia;
import com.gym.entity.Rol;
import com.gym.entity.Usuario;
import com.gym.repository.AsistenciaRepository;
import com.gym.repository.MembresiaRepository;
import com.gym.repository.PagoRepository;
import com.gym.repository.RolRepository;
import com.gym.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Transactional
public class UsuarioService {
    
    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private AsistenciaRepository asistenciaRepository;
    
    @Autowired
    private RolRepository rolRepository;
    
    @Autowired
    private MembresiaRepository membresiaRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    public List<UsuarioResponse> getAllUsuarios() {
        return usuarioRepository.findAll().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    public UsuarioResponse getUsuarioById(Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + id));
        return convertToResponse(usuario);
    }
    
    public UsuarioResponse createUsuario(UsuarioRequest request) {
        if (usuarioRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new RuntimeException("Ya existe un usuario con este email");
        }
        
        Usuario usuario = new Usuario();
        usuario.setNombres(request.getNombres());
        usuario.setApellidos(request.getApellidos());
        usuario.setEmail(request.getEmail().toLowerCase(Locale.ROOT));
        usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        
        Rol rol = rolRepository.findById(request.getRolId())
                .orElseThrow(() -> new RuntimeException("Rol no encontrado"));
        usuario.setRol(rol);
        
        if (request.getMembresiaId() != null) {
            Membresia membresia = membresiaRepository.findById(request.getMembresiaId())
                    .orElseThrow(() -> new RuntimeException("Membresía no encontrada"));
            usuario.setMembresia(membresia);
        }
        
        Usuario savedUsuario = usuarioRepository.save(usuario);
        return convertToResponse(savedUsuario);
    }
    
    public UsuarioResponse registrarCliente(RegistroRequest registro) {
        if (registro.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RuntimeException("La contraseña es demasiado larga");
        }
        Rol cliente = rolRepository.findByDescRol("CLIENTE")
                .orElseThrow(() -> new RuntimeException("Rol no encontrado"));
        return createUsuario(new UsuarioRequest(registro.nombres().trim(), registro.apellidos().trim(),
                registro.email(), registro.password(), cliente.getIdRoles(), null));
    }

    public UsuarioResponse updateUsuario(Integer id, UsuarioRequest request) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        
        if (!usuario.getEmail().equalsIgnoreCase(request.getEmail()) && 
            usuarioRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new RuntimeException("Ya existe un usuario con este email");
        }
        
        usuario.setNombres(request.getNombres());
        usuario.setApellidos(request.getApellidos());
        usuario.setEmail(request.getEmail().toLowerCase(Locale.ROOT));
        
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            usuario.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        
        Rol rol = rolRepository.findById(request.getRolId())
                .orElseThrow(() -> new RuntimeException("Rol no encontrado"));
        usuario.setRol(rol);
        
        if (request.getMembresiaId() != null) {
            Membresia membresia = membresiaRepository.findById(request.getMembresiaId())
                    .orElseThrow(() -> new RuntimeException("Membresía no encontrada"));
            usuario.setMembresia(membresia);
        } else {
            usuario.setMembresia(null);
        }
        
        Usuario updatedUsuario = usuarioRepository.save(usuario);
        return convertToResponse(updatedUsuario);
    }
    
    public void deleteUsuario(Integer id) {
        if (!usuarioRepository.existsById(id)) {
            throw new RuntimeException("Usuario no encontrado");
        }
        if (pagoRepository.existsByUsuarioIdUsuarios(id) || asistenciaRepository.existsByUsuarioIdUsuarios(id)) {
            throw new RuntimeException("No se puede eliminar el usuario porque tiene pagos o asistencias registradas");
        }
        usuarioRepository.deleteById(id);
    }
    
    public List<UsuarioResponse> getUsuariosByRol(String rolDesc) {
        return usuarioRepository.findByRolDesc(rolDesc).stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }
    
    // Un usuario sin rol de administrador no puede cambiar su propio rol ni su membresía
    public boolean conservaRolYMembresia(Integer id, UsuarioRequest request) {
        return usuarioRepository.findById(id)
                .map(usuario -> {
                    Integer membresiaActual = usuario.getMembresia() != null
                            ? usuario.getMembresia().getIdMembresias() : null;
                    return usuario.getRol().getIdRoles().equals(request.getRolId())
                            && Objects.equals(membresiaActual, request.getMembresiaId());
                })
                .orElse(false);
    }
    
    private UsuarioResponse convertToResponse(Usuario usuario) {
        UsuarioResponse response = new UsuarioResponse();
        response.setIdUsuarios(usuario.getIdUsuarios());
        response.setNombres(usuario.getNombres());
        response.setApellidos(usuario.getApellidos());
        response.setEmail(usuario.getEmail());
        response.setFechaCreacion(usuario.getFechaCreacion());
        response.setFechaModificacion(usuario.getFechaModificacion());
        response.setRol(usuario.getRol().getDescRol());
        response.setMembresia(usuario.getMembresia() != null ? usuario.getMembresia().getDescMembresia() : null);
        response.setMembresiaId(usuario.getMembresia() != null ? usuario.getMembresia().getIdMembresias() : null);
        return response;
    }
}
