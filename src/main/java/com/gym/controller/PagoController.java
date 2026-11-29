package com.gym.controller;

import com.gym.dto.PagoRequest;
import com.gym.dto.VigenciaResponse;
import com.gym.entity.Comprobante;
import com.gym.entity.Pago;
import com.gym.security.UserPrincipal;
import com.gym.service.PagoService;
import com.gym.service.TipoComprobante;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/pagos")
@Tag(name = "Pagos", description = "Endpoints para gestión de pagos de membresías")
@CrossOrigin(origins = "*", maxAge = 3600)
@SecurityRequirement(name = "bearerAuth")
public class PagoController {
    
    @Autowired
    private PagoService pagoService;
    
    @GetMapping
    @Operation(summary = "Obtener todos los pagos", description = "Obtiene la lista de todos los pagos (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<Pago>> getAllPagos() {
        List<Pago> pagos = pagoService.getAllPagos();
        return ResponseEntity.ok(pagos);
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Obtener pago por ID", description = "Obtiene un pago específico por su ID")
    @PreAuthorize("hasRole('ADMINISTRADOR') or @pagoService.getPagoById(#id).usuario.idUsuarios == authentication.principal.id")
    public ResponseEntity<Pago> getPagoById(@PathVariable Integer id) {
        try {
            Pago pago = pagoService.getPagoById(id);
            return ResponseEntity.ok(pago);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @GetMapping("/usuario/{usuarioId}")
    @Operation(summary = "Obtener pagos por usuario", description = "Obtiene todos los pagos de un usuario específico")
    @PreAuthorize("hasRole('ADMINISTRADOR') or #usuarioId == authentication.principal.id")
    public ResponseEntity<List<Pago>> getPagosByUsuario(@PathVariable Integer usuarioId) {
        List<Pago> pagos = pagoService.getPagosByUsuario(usuarioId);
        return ResponseEntity.ok(pagos);
    }
    
    @PostMapping(value = "/solicitar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Enviar transferencia", description = "El cliente envía su comprobante. El pago queda PENDIENTE hasta que un administrador lo revise")
    @PreAuthorize("hasRole('CLIENTE')")
    public ResponseEntity<?> solicitarPago(@RequestParam Integer membresiaId,
                                           @RequestPart("comprobante") MultipartFile comprobante,
                                           @AuthenticationPrincipal UserPrincipal usuario) throws IOException {
        try {
            Pago pago = pagoService.solicitarPago(usuario.getId(), membresiaId, comprobante.getBytes());
            return ResponseEntity.status(HttpStatus.CREATED).body(pago);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/procesar")
    @Operation(summary = "Registrar cobro", description = "El administrador registra un cobro, que queda aprobado al instante")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<?> procesarPago(@Valid @RequestBody PagoRequest pagoRequest) {
        try {
            Pago pago = pagoService.registrarPagoAprobado(pagoRequest);
            return ResponseEntity.status(HttpStatus.CREATED).body(pago);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/comprobante")
    @Operation(summary = "Ver comprobante", description = "Solo para el administrador y el dueño del pago")
    @PreAuthorize("hasRole('ADMINISTRADOR') or @pagoService.esDelUsuario(#id, authentication.principal.id)")
    public ResponseEntity<byte[]> getComprobante(@PathVariable Integer id) {
        try {
            Comprobante comprobante = pagoService.getComprobante(id);
            String extension = TipoComprobante.porContentType(comprobante.getTipo())
                    .map(TipoComprobante::extension).orElse("bin");
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(comprobante.getTipo()))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"comprobante-" + id + "." + extension + "\"")
                    .body(comprobante.getDatos());
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/usuario/{usuarioId}/vigencia")
    @Operation(summary = "Vigencia del plan", description = "Plan activo, fecha de vencimiento y períodos pagados de un usuario")
    @PreAuthorize("hasRole('ADMINISTRADOR') or #usuarioId == authentication.principal.id")
    public ResponseEntity<VigenciaResponse> getVigencia(@PathVariable Integer usuarioId) {
        return ResponseEntity.ok(pagoService.getVigencia(usuarioId));
    }

    @GetMapping("/estado/{estado}")
    @Operation(summary = "Obtener pagos por estado", description = "Obtiene todos los pagos con un estado específico (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<Pago>> getPagosByEstado(@PathVariable String estado) {
        List<Pago> pagos = pagoService.getPagosByEstado(estado);
        return ResponseEntity.ok(pagos);
    }
    
    @GetMapping("/metodo/{metodoPago}")
    @Operation(summary = "Obtener pagos por método", description = "Obtiene todos los pagos realizados con un método específico (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<Pago>> getPagosByMetodoPago(@PathVariable String metodoPago) {
        List<Pago> pagos = pagoService.getPagosByMetodoPago(metodoPago);
        return ResponseEntity.ok(pagos);
    }
    
    @GetMapping("/rango")
    @Operation(summary = "Obtener pagos por rango de fechas", description = "Obtiene pagos en un rango de fechas específico (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<List<Pago>> getPagosByFechaRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaFin) {
        List<Pago> pagos = pagoService.getPagosByFechaRange(fechaInicio, fechaFin);
        return ResponseEntity.ok(pagos);
    }
    
    @GetMapping("/ingresos")
    @Operation(summary = "Obtener total de ingresos", description = "Obtiene el total de ingresos en un rango de fechas (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<BigDecimal> getTotalIngresos(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaFin) {
        BigDecimal total = pagoService.getTotalIngresosByFecha(fechaInicio, fechaFin);
        return ResponseEntity.ok(total);
    }
    
    @PutMapping("/{id}/estado")
    @Operation(summary = "Actualizar estado de pago", description = "COMPLETADO aprueba, RECHAZADO requiere motivo y CANCELADO anula (solo administradores)")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<?> actualizarEstadoPago(@PathVariable Integer id, @RequestParam String estado,
                                                  @RequestParam(required = false) String motivo) {
        try {
            Pago pago = pagoService.actualizarEstadoPago(id, estado, motivo);
            return ResponseEntity.ok(pago);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }
}
