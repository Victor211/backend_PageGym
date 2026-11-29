package com.gym.config;

import com.gym.entity.Membresia;
import com.gym.entity.Rol;
import com.gym.entity.Usuario;
import com.gym.repository.MembresiaRepository;
import com.gym.repository.RolRepository;
import com.gym.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);
    private static final int LARGO_MINIMO = 12;
    // Solo sirven para detectar y reemplazar la cuenta creada por versiones anteriores
    private static final String EMAIL_ANTIGUO = "admin@gimnasio.com";
    private static final String CONTRASENA_ANTIGUA = "admin123";

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Autowired
    private RolRepository rolRepository;
    
    @Autowired
    private MembresiaRepository membresiaRepository;
    
    @Autowired
    private UsuarioRepository usuarioRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Override
    public void run(String... args) throws Exception {
        System.out.println("🚀 Iniciando DataInitializer...");
        
        // Inicializar roles si no existen
        Rol adminRole = null;
        Rol clienteRole = null;
        
        if (rolRepository.count() == 0) {
            System.out.println("📝 Creando roles...");
            adminRole = new Rol();
            adminRole.setDescRol("ADMINISTRADOR");
            adminRole.setEstado(1);
            adminRole = rolRepository.save(adminRole);
            System.out.println("✅ Rol ADMINISTRADOR creado con ID: " + adminRole.getIdRoles());
            
            clienteRole = new Rol();
            clienteRole.setDescRol("CLIENTE");
            clienteRole.setEstado(1);
            clienteRole = rolRepository.save(clienteRole);
            System.out.println("✅ Rol CLIENTE creado con ID: " + clienteRole.getIdRoles());
        } else {
            System.out.println("📋 Roles ya existen, buscando...");
            adminRole = rolRepository.findByDescRol("ADMINISTRADOR").orElse(null);
            clienteRole = rolRepository.findByDescRol("CLIENTE").orElse(null);
            System.out.println("📋 Rol ADMINISTRADOR encontrado: " + (adminRole != null ? adminRole.getIdRoles() : "NO ENCONTRADO"));
        }
        
        // Inicializar membresías si no existen (precios en guaraníes)
        if (membresiaRepository.count() == 0) {
            crearMembresia("Plan Diario", "15000", 1);
            crearMembresia("Plan Semanal", "45000", 7);
            crearMembresia("Plan Mensual", "120000", 30);
        }
        
        validarContrasenaConfigurada();
        reemplazarContrasenaPorDefecto();
        crearAdministrador(adminRole);
    }

    private void crearMembresia(String descripcion, String precio, int duracionDias) {
        Membresia membresia = new Membresia();
        membresia.setDescMembresia(descripcion);
        membresia.setPrecio(new BigDecimal(precio));
        membresia.setDuracionDias(duracionDias);
        membresiaRepository.save(membresia);
    }

    private void validarContrasenaConfigurada() {
        if (!adminPassword.isBlank()
                && (adminPassword.length() < LARGO_MINIMO || CONTRASENA_ANTIGUA.equals(adminPassword))) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD debe tener al menos " + LARGO_MINIMO + " caracteres");
        }
    }

    // Las versiones anteriores creaban un administrador con una contraseña pública.
    // Si la cuenta todavía la usa, se reemplaza; sin reemplazo, la aplicación no arranca.
    private void reemplazarContrasenaPorDefecto() {
        usuarioRepository.findByEmailIgnoreCase(EMAIL_ANTIGUO)
                .filter(usuario -> passwordEncoder.matches(CONTRASENA_ANTIGUA, usuario.getPasswordHash()))
                .ifPresent(usuario -> {
                    if (adminPassword.isBlank()) {
                        throw new IllegalStateException("La cuenta " + EMAIL_ANTIGUO
                                + " usa la contraseña por defecto. Define ADMIN_PASSWORD para reemplazarla.");
                    }
                    usuario.setPasswordHash(passwordEncoder.encode(adminPassword));
                    usuarioRepository.save(usuario);
                    logger.warn("Se reemplazó la contraseña por defecto de {}", EMAIL_ANTIGUO);
                });
    }

    // Inicializar usuario administrador si no existe
    private void crearAdministrador(Rol adminRole) {
        if (adminRole == null || usuarioRepository.existsByEmailIgnoreCase(adminEmail)) {
            return;
        }
        if (adminPassword.isBlank()) {
            logger.warn("No se creó el administrador: define la variable de entorno ADMIN_PASSWORD");
            return;
        }

        Usuario admin = new Usuario();
        admin.setNombres("Administrador");
        admin.setApellidos("Sistema");
        admin.setEmail(adminEmail.toLowerCase(Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setRol(adminRole);

        usuarioRepository.save(admin);
        logger.info("Usuario administrador creado: {}", admin.getEmail());
    }
}
