package org.example.projeto.support.infrastructure;

import java.util.List;
import org.example.projeto.support.domain.SupportMessage;
import org.example.projeto.support.domain.SupportMessageStatus;
import org.example.projeto.support.domain.SupportPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportMessageRepository extends JpaRepository<SupportMessage, Long> {

    @Query("""
            SELECT m FROM SupportMessage m
            WHERE (:status IS NULL OR m.status = :status)
              AND (:priority IS NULL OR m.priority = :priority)
            ORDER BY m.createdAt DESC
            """)
    List<SupportMessage> findFiltered(
            @Param("status") SupportMessageStatus status,
            @Param("priority") SupportPriority priority
    );
}
