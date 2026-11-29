package com.gym.repository;

import com.gym.entity.Pago;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {
    
    List<Pago> findByUsuarioIdUsuarios(Integer usuarioId);
    
    List<Pago> findByEstadoIgnoreCase(String estado);
    
    List<Pago> findByMetodoPagoIgnoreCase(String metodoPago);
    
    @Query("SELECT p FROM Pago p WHERE p.fechaPago BETWEEN :fechaInicio AND :fechaFin")
    List<Pago> findByFechaRange(@Param("fechaInicio") LocalDateTime fechaInicio, 
                               @Param("fechaFin") LocalDateTime fechaFin);
    
    @Query("SELECT p FROM Pago p WHERE p.usuario.idUsuarios = :usuarioId AND p.estado = :estado")
    List<Pago> findByUsuarioAndEstado(@Param("usuarioId") Integer usuarioId, 
                                     @Param("estado") String estado);
    
    // Los pagos anteriores a guardar el monto usan el precio actual del plan
    @Query("SELECT SUM(COALESCE(p.monto, m.precio)) FROM Pago p JOIN p.membresia m " +
           "WHERE UPPER(p.estado) = 'COMPLETADO' AND p.fechaPago BETWEEN :fechaInicio AND :fechaFin")
    BigDecimal getTotalIngresosByFecha(@Param("fechaInicio") LocalDateTime fechaInicio,
                                      @Param("fechaFin") LocalDateTime fechaFin);

    @Query("SELECT p.usuario.idUsuarios FROM Pago p WHERE p.idPagos = :pagoId")
    Optional<Integer> findUsuarioIdByPagoId(@Param("pagoId") Integer pagoId);

    boolean existsByUsuarioIdUsuariosAndEstado(Integer usuarioId, String estado);

    // Períodos aprobados que todavía no vencieron, en orden
    @Query("SELECT p FROM Pago p WHERE p.usuario.idUsuarios = :usuarioId AND p.estado = 'COMPLETADO' " +
           "AND p.fechaVencimiento >= :desde ORDER BY p.fechaInicio")
    List<Pago> findPeriodosVigentes(@Param("usuarioId") Integer usuarioId, @Param("desde") LocalDate desde);

    @Query("SELECT p FROM Pago p WHERE p.membresia.idMembresias = :membresiaId")
    List<Pago> findByMembresiaId(@Param("membresiaId") Integer membresiaId);
    
    boolean existsByUsuarioIdUsuarios(Integer usuarioId);
    
    boolean existsByMembresiaIdMembresias(Integer membresiaId);
}
