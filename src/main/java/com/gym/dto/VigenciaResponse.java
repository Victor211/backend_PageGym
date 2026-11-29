package com.gym.dto;

import java.time.LocalDate;
import java.util.List;

// Estado del plan de un cliente, pensado para mostrar su calendario
public record VigenciaResponse(
        boolean activa,
        String plan,
        LocalDate fechaInicio,
        // Último día cubierto, contando las renovaciones consecutivas
        LocalDate fechaVencimiento,
        // 0 significa que vence hoy; vacío si no tiene plan activo
        Long diasRestantes,
        boolean pagoPendiente,
        List<Periodo> periodos) {

    public record Periodo(String plan, LocalDate fechaInicio, LocalDate fechaVencimiento) {
    }
}
