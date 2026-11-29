package com.gym.repository;

import com.gym.entity.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    
    Optional<Usuario> findByEmailIgnoreCase(String email);
    
    boolean existsByEmailIgnoreCase(String email);
    
    @Query("SELECT u FROM Usuario u WHERE LOWER(u.rol.descRol) = LOWER(:rolDesc)")
    List<Usuario> findByRolDesc(@Param("rolDesc") String rolDesc);
    
    @Query("SELECT u FROM Usuario u WHERE u.membresia.idMembresias = :membresiaId")
    List<Usuario> findByMembresiaId(@Param("membresiaId") Integer membresiaId);
    
    @Query("SELECT u FROM Usuario u WHERE LOWER(u.nombres) LIKE LOWER(CONCAT('%', :nombre, '%')) OR LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :apellido, '%'))")
    List<Usuario> findByNombresOrApellidos(@Param("nombre") String nombre, @Param("apellido") String apellido);
    
    boolean existsByMembresiaIdMembresias(Integer membresiaId);

    // Bloquea al usuario para que sus pagos se registren y resuelvan de a uno
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.idUsuarios = :usuarioId")
    Optional<Usuario> bloquearPorId(@Param("usuarioId") Integer usuarioId);
}
