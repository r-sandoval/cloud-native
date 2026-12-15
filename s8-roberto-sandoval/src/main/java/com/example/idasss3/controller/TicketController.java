package com.example.idasss3.controller;

import com.example.idasss3.service.S3Service;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/tickets")
@PreAuthorize
public class TicketController {

    public record Ticket(
            String id,
            String eventoId,
            String usuarioId,
            String asiento,
            double precio,
            String estado,
            Instant creadoEn
    ) {}

    public record TicketRequest(
            String eventoId,
            String usuarioId,
            String asiento,
            double precio
    ) {}

    public record TicketUpdateRequest(
            String asiento,
            Double precio,
            String estado
    ) {}

    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();
    private final S3Service s3Service;

    public TicketController(S3Service s3Service) {
        this.s3Service = s3Service;
    }

    @PostMapping
    public ResponseEntity<Ticket> generarTicket(@RequestBody TicketRequest req) {
        String id = "TCK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Ticket ticket = new Ticket(
                id,
                req.eventoId(),
                req.usuarioId(),
                req.asiento(),
                req.precio(),
                "RESERVADO",
                Instant.now()
        );
        tickets.put(id, ticket);
        return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
    }

    @PostMapping("/{ticketId}/s3")
    public ResponseEntity<?> subirTicketAS3(@PathVariable String ticketId) {
        Ticket ticket = tickets.get(ticketId);
        if (ticket == null) {
            return ResponseEntity.notFound().build();
        }
        String key = String.format("eventos/%s/usuarios/%s/%s.json",
                ticket.eventoId(), ticket.usuarioId(), ticket.id());
        String payload = String.format(
                "{\"id\":\"%s\",\"eventoId\":\"%s\",\"usuarioId\":\"%s\",\"asiento\":\"%s\",\"precio\":%.2f,\"estado\":\"%s\"}",
                ticket.id(), ticket.eventoId(), ticket.usuarioId(), ticket.asiento(), ticket.precio(), ticket.estado()
        );
        s3Service.uploadTicket(key, payload);
        return ResponseEntity.ok(Map.of("message", "Ticket subido a S3", "s3Key", key));
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> descargarTickets(
            @RequestParam(required = false) String usuarioId,
            @RequestParam(required = false) String eventoId) throws IOException {

        List<Ticket> filtrados = tickets.values().stream()
                .filter(t -> usuarioId == null || usuarioId.isBlank() || t.usuarioId().equalsIgnoreCase(usuarioId))
                .filter(t -> eventoId == null || eventoId.isBlank() || t.eventoId().equalsIgnoreCase(eventoId))
                .toList();

        if (filtrados.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos, StandardCharsets.UTF_8)) {
            for (Ticket t : filtrados) {
                String key = String.format("eventos/%s/usuarios/%s/%s.json",
                        t.eventoId(), t.usuarioId(), t.id());
                byte[] data;
                try {
                    data = s3Service.downloadObject(key);
                } catch (Exception ex) {
                    String json = String.format(
                            "{\"id\":\"%s\",\"eventoId\":\"%s\",\"usuarioId\":\"%s\",\"asiento\":\"%s\",\"precio\":%.2f,\"estado\":\"%s\"}",
                            t.id(), t.eventoId(), t.usuarioId(), t.asiento(), t.precio(), t.estado()
                    );
                    data = json.getBytes(StandardCharsets.UTF_8);
                }
                zos.putNextEntry(new ZipEntry(t.id() + ".json"));
                zos.write(data);
                zos.closeEntry();
            }
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets.zip\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(baos.toByteArray());
    }

    @PutMapping("/{ticketId}")
    public ResponseEntity<Ticket> modificarTicket(
            @PathVariable String ticketId,
            @RequestBody TicketUpdateRequest req) {
        Ticket actual = tickets.get(ticketId);
        if (actual == null) {
            return ResponseEntity.notFound().build();
        }
        Ticket actualizado = new Ticket(
                actual.id(),
                actual.eventoId(),
                actual.usuarioId(),
                req.asiento() != null ? req.asiento() : actual.asiento(),
                req.precio() != null ? req.precio() : actual.precio(),
                req.estado() != null ? req.estado() : actual.estado(),
                actual.creadoEn()
        );
        tickets.put(ticketId, actualizado);
        return ResponseEntity.ok(actualizado);
    }

    @DeleteMapping("/{ticketId}")
    public ResponseEntity<?> eliminarTicket(@PathVariable String ticketId) {
        Ticket eliminado = tickets.remove(ticketId);
        if (eliminado == null) {
            return ResponseEntity.notFound().build();
        }
        String key = String.format("eventos/%s/usuarios/%s/%s.json",
                eliminado.eventoId(), eliminado.usuarioId(), eliminado.id());
        try {
            s3Service.deleteObject(key);
        } catch (Exception ignored) {
        }
        return ResponseEntity.ok(Map.of("message", "Ticket eliminado", "id", ticketId));
    }

    @GetMapping("/stats/events/{eventoId}")
    public ResponseEntity<?> estadisticasPorEvento(@PathVariable String eventoId) {
        List<Ticket> delEvento = tickets.values().stream()
                .filter(t -> t.eventoId().equalsIgnoreCase(eventoId))
                .toList();

        long totalReservas = delEvento.size();
        long vendidos = delEvento.stream().filter(t -> "VENDIDO".equalsIgnoreCase(t.estado())).count();
        long reservados = delEvento.stream().filter(t -> "RESERVADO".equalsIgnoreCase(t.estado())).count();
        double ventasTotales = delEvento.stream()
                .filter(t -> !"CANCELADO".equalsIgnoreCase(t.estado()))
                .mapToDouble(Ticket::precio)
                .sum();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("eventoId", eventoId);
        stats.put("totalReservas", totalReservas);
        stats.put("ticketsReservados", reservados);
        stats.put("ticketsVendidos", vendidos);
        stats.put("ventasTotales", ventasTotales);
        return ResponseEntity.ok(stats);
    }
}
