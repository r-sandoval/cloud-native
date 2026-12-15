package com.example.idasss3.repository;

import com.example.idasss3.entity.TicketEventoQueueEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketEventoQueueRepository extends JpaRepository<TicketEventoQueueEntity, Long> {
    List<TicketEventoQueueEntity> findByEventoIdIgnoreCase(String eventoId);
}
