package org.example.projeto.subscriptions.infrastructure;

import org.example.projeto.subscriptions.domain.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
