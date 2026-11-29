package com.gym.service;

import com.gym.dto.PagoRequest;
import com.gym.dto.VigenciaResponse;
import com.gym.entity.Comprobante;
import com.gym.entity.Membresia;
import com.gym.entity.Pago;
import com.gym.entity.Usuario;
import com.gym.repository.ComprobanteRepository;
import com.gym.repository.MembresiaRepository;
import com.gym.repository.PagoRepository;
import com.gym.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional
public class PagoService {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String COMPLETADO = "COMPLETADO";
    public static final String RECHAZADO = "RECHAZADO";
    public static final String CANCELADO = "CANCELADO";
    public static final int MAXIMO_COMPROBANTE = 5 * 1024 * 1024;
    private static final Set<String> METODOS = Set.of("EFECTIVO", "TARJETA", "TRANSFERENCIA");

    @Autowired
    private PagoRepository pagoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MembresiaRepository membresiaRepository;

    @Autowired
    private ComprobanteRepository comprobanteRepository;

    @Autowired
    private Clock reloj;

    public List<Pago> getAllPagos() {
        return pagoRepository.findAll();
    }

    public List<Pago> getPagosByUsuario(Integer usuarioId) {
        return pagoRepository.findByUsuarioIdUsuarios(usuarioId);
    }

    public Pago getPagoById(Integer id) {
        return pagoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pago no encontrado con ID: " + id));
    }

    // El cliente envía su transferencia: queda pendiente hasta que un administrador la revise
    public Pago solicitarPago(Integer usuarioId, Integer membresiaId, byte[] archivo) {
        if (archivo == null || archivo.length == 0) {
            throw new RuntimeException("Debes adjuntar el comprobante");
        }
        if (archivo.length > MAXIMO_COMPROBANTE) {
            throw new RuntimeException("El comprobante no puede superar los 5 MB");
        }
        TipoComprobante tipo = TipoComprobante.detectar(archivo)
                .orElseThrow(() -> new RuntimeException("El comprobante debe ser una imagen JPG, PNG, WEBP o un PDF"));

        Usuario usuario = bloquearUsuario(usuarioId);
        if (pagoRepository.existsByUsuarioIdUsuariosAndEstado(usuarioId, PENDIENTE)) {
            throw new RuntimeException("Ya tienes un pago pendiente de aprobación");
        }

        Pago pago = nuevoPago(usuario, buscarMembresia(membresiaId), "TRANSFERENCIA");
        pago.setComprobanteTipo(tipo.contentType());
        Pago guardado = pagoRepository.save(pago);
        comprobanteRepository.save(new Comprobante(guardado, tipo.contentType(), archivo));
        return guardado;
    }

    // Cobro registrado por el administrador: queda aprobado al instante
    public Pago registrarPagoAprobado(PagoRequest request) {
        String metodo = request.getMetodoPago().trim().toUpperCase(Locale.ROOT);
        if (!METODOS.contains(metodo)) {
            throw new RuntimeException("Método de pago no válido. Usa EFECTIVO, TARJETA o TRANSFERENCIA");
        }
        Usuario usuario = bloquearUsuario(request.getUsuarioId());
        Pago pago = nuevoPago(usuario, buscarMembresia(request.getMembresiaId()), metodo);
        aprobar(pago);
        return pagoRepository.save(pago);
    }

    // Cambios permitidos: PENDIENTE -> COMPLETADO, RECHAZADO o CANCELADO; COMPLETADO -> CANCELADO
    public Pago actualizarEstadoPago(Integer pagoId, String nuevoEstado, String motivo) {
        Integer usuarioId = pagoRepository.findUsuarioIdByPagoId(pagoId)
                .orElseThrow(() -> new RuntimeException("Pago no encontrado"));
        // Primero se bloquea al usuario y después se lee el pago, para ver su estado actual
        Usuario usuario = bloquearUsuario(usuarioId);
        Pago pago = getPagoById(pagoId);

        String estado = nuevoEstado.trim().toUpperCase(Locale.ROOT);
        boolean pendiente = PENDIENTE.equals(pago.getEstado());
        boolean permitido = switch (estado) {
            case COMPLETADO, RECHAZADO -> pendiente;
            case CANCELADO -> pendiente || COMPLETADO.equals(pago.getEstado());
            default -> false;
        };
        if (!permitido) {
            throw new RuntimeException("No se puede pasar un pago de " + pago.getEstado() + " a " + estado);
        }

        if (COMPLETADO.equals(estado)) {
            aprobar(pago);
            return pagoRepository.save(pago);
        }

        if (RECHAZADO.equals(estado)) {
            if (motivo == null || motivo.isBlank() || motivo.trim().length() > 255) {
                throw new RuntimeException("Indica el motivo del rechazo (máximo 255 caracteres)");
            }
            pago.setMotivoRechazo(motivo.trim());
        }

        boolean anulaAprobado = COMPLETADO.equals(pago.getEstado());
        pago.setEstado(estado);
        pago.setFechaResolucion(LocalDateTime.now(reloj));
        pago.setFechaInicio(null);
        pago.setFechaVencimiento(null);
        Pago guardado = pagoRepository.save(pago);

        if (anulaAprobado) {
            // El plan del usuario pasa a ser el del período aprobado que le quede
            usuario.setMembresia(pagoRepository.findPeriodosVigentes(usuarioId, LocalDate.now(reloj)).stream()
                    .filter(p -> !p.getIdPagos().equals(pagoId))
                    .findFirst()
                    .map(Pago::getMembresia)
                    .orElse(null));
            usuarioRepository.save(usuario);
        }
        return guardado;
    }

    @Transactional(readOnly = true)
    public Comprobante getComprobante(Integer pagoId) {
        return comprobanteRepository.findByPagoIdPagos(pagoId)
                .orElseThrow(() -> new RuntimeException("El pago no tiene comprobante"));
    }

    // Usado para autorizar el acceso a un comprobante
    @Transactional(readOnly = true)
    public boolean esDelUsuario(Integer pagoId, Integer usuarioId) {
        return pagoRepository.findUsuarioIdByPagoId(pagoId)
                .map(usuarioId::equals)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public VigenciaResponse getVigencia(Integer usuarioId) {
        LocalDate hoy = LocalDate.now(reloj);
        List<Pago> periodos = pagoRepository.findPeriodosVigentes(usuarioId, hoy);
        Pago actual = periodos.stream()
                .filter(p -> !p.getFechaInicio().isAfter(hoy))
                .findFirst()
                .orElse(null);

        LocalDate fin = null;
        if (actual != null) {
            fin = actual.getFechaVencimiento();
            for (Pago p : periodos) {
                if (!p.getFechaInicio().isAfter(fin.plusDays(1)) && p.getFechaVencimiento().isAfter(fin)) {
                    fin = p.getFechaVencimiento();
                }
            }
        }

        return new VigenciaResponse(
                actual != null,
                actual != null ? actual.getMembresia().getDescMembresia() : null,
                actual != null ? actual.getFechaInicio() : null,
                fin,
                fin != null ? ChronoUnit.DAYS.between(hoy, fin) : null,
                pagoRepository.existsByUsuarioIdUsuariosAndEstado(usuarioId, PENDIENTE),
                periodos.stream()
                        .map(p -> new VigenciaResponse.Periodo(p.getMembresia().getDescMembresia(),
                                p.getFechaInicio(), p.getFechaVencimiento()))
                        .toList());
    }

    public List<Pago> getPagosByEstado(String estado) {
        return pagoRepository.findByEstadoIgnoreCase(estado);
    }

    public List<Pago> getPagosByMetodoPago(String metodoPago) {
        return pagoRepository.findByMetodoPagoIgnoreCase(metodoPago);
    }

    public List<Pago> getPagosByFechaRange(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        return pagoRepository.findByFechaRange(fechaInicio, fechaFin);
    }

    public BigDecimal getTotalIngresosByFecha(LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        BigDecimal total = pagoRepository.getTotalIngresosByFecha(fechaInicio, fechaFin);
        return total != null ? total : BigDecimal.ZERO;
    }

    private Usuario bloquearUsuario(Integer usuarioId) {
        return usuarioRepository.bloquearPorId(usuarioId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }

    private Membresia buscarMembresia(Integer membresiaId) {
        return membresiaRepository.findById(membresiaId)
                .orElseThrow(() -> new RuntimeException("Membresía no encontrada"));
    }

    private Pago nuevoPago(Usuario usuario, Membresia membresia, String metodo) {
        Pago pago = new Pago();
        pago.setUsuario(usuario);
        pago.setMembresia(membresia);
        pago.setMonto(membresia.getPrecio());
        pago.setMetodoPago(metodo);
        pago.setFechaPago(LocalDateTime.now(reloj));
        pago.setEstado(PENDIENTE);
        return pago;
    }

    // El plan corre desde la aprobación. Si ya tiene días pagados, el nuevo período empieza después
    private void aprobar(Pago pago) {
        Usuario usuario = pago.getUsuario();
        LocalDate hoy = LocalDate.now(reloj);
        List<Pago> vigentes = pagoRepository.findPeriodosVigentes(usuario.getIdUsuarios(), hoy);
        LocalDate inicio = vigentes.stream()
                .map(p -> p.getFechaVencimiento().plusDays(1))
                .max(LocalDate::compareTo)
                .orElse(hoy);

        pago.setEstado(COMPLETADO);
        pago.setFechaResolucion(LocalDateTime.now(reloj));
        pago.setFechaInicio(inicio);
        pago.setFechaVencimiento(inicio.plusDays(pago.getMembresia().getDuracionDias() - 1L));

        if (vigentes.isEmpty()) {
            usuario.setMembresia(pago.getMembresia());
            usuarioRepository.save(usuario);
        }
    }
}
