package com.example.idasss3.controller;

import com.example.idasss3.entity.TicketEventoQueueEntity;
import com.example.idasss3.messaging.TicketQueueConsumer;
import com.example.idasss3.repository.TicketEventoQueueRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tickets/cola1")
public class TicketQueueController {

    private final TicketQueueConsumer consumer;
    private final TicketEventoQueueRepository repository;

    public TicketQueueController(TicketQueueConsumer consumer, TicketEventoQueueRepository repository) {
        this.consumer = consumer;
        this.repository = repository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/consumir")
    public ResponseEntity<?> consumirYGuardarEnOracle(@RequestParam(defaultValue = "20") int maxMensajes) {
        List<TicketEventoQueueEntity> guardados = consumer.consumirCola1YGuardarEnOracle(maxMensajes);
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("mensaje", "Proceso de consumo desde Cola 1 finalizado");
        resp.put("guardadosEnOracle", guardados.size());
        resp.put("registros", guardados);
        return ResponseEntity.ok(resp);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/oracle")
    public ResponseEntity<List<TicketEventoQueueEntity>> listarGuardadosEnOracle() {
        return ResponseEntity.ok(repository.findAll());
    }
}
