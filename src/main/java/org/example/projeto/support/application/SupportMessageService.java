package org.example.projeto.support.application;

import java.util.List;
import java.util.Optional;
import org.example.projeto.support.domain.SupportMessage;
import org.example.projeto.support.domain.SupportMessageNotFoundException;
import org.example.projeto.support.domain.SupportMessageNotReclassifiableException;
import org.example.projeto.support.domain.SupportMessageStatus;
import org.example.projeto.support.domain.SupportPriority;
import org.example.projeto.support.infrastructure.SupportMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportMessageService {

    private static final Logger log = LoggerFactory.getLogger(SupportMessageService.class);

    private final SupportMessageRepository supportMessageRepository;
    private final AiClassificationClient aiClassificationClient;
    private final SupportClassificationParser classificationParser;

    public SupportMessageService(
            SupportMessageRepository supportMessageRepository,
            AiClassificationClient aiClassificationClient,
            SupportClassificationParser classificationParser
    ) {
        this.supportMessageRepository = supportMessageRepository;
        this.aiClassificationClient = aiClassificationClient;
        this.classificationParser = classificationParser;
    }

    /**
     * Persiste primeiro (status pendente) e só então tenta classificar.
     * Falha de IA nunca descarta a mensagem do cliente.
     */
    @Transactional
    public SupportMessage create(CreateSupportMessageCommand command) {
        validateCreate(command);
        SupportMessage message = supportMessageRepository.save(new SupportMessage(
                blankToNull(command.customerId()),
                blankToNull(command.email()),
                command.subject().trim(),
                command.message().trim()
        ));
        applyClassification(message);
        return message;
    }

    @Transactional(readOnly = true)
    public List<SupportMessage> list(SupportMessageStatus status, SupportPriority priority) {
        return supportMessageRepository.findFiltered(status, priority);
    }

    @Transactional
    public SupportMessage reclassify(Long id) {
        SupportMessage message = supportMessageRepository.findById(id)
                .orElseThrow(() -> new SupportMessageNotFoundException(id));
        if (!message.canReclassify()) {
            throw new SupportMessageNotReclassifiableException(id, message.getStatus());
        }
        applyClassification(message);
        return message;
    }

    private void applyClassification(SupportMessage message) {
        try {
            String raw = aiClassificationClient.classifyRaw(message.getSubject(), message.getMessage());
            Optional<StructuredClassification> parsed = classificationParser.parse(raw);
            if (parsed.isPresent()) {
                StructuredClassification classification = parsed.get();
                message.markClassified(
                        classification.category(),
                        classification.priority(),
                        classification.suggestedReply(),
                        raw
                );
            } else {
                message.markNeedsReview(raw);
            }
        } catch (AiServiceException ex) {
            log.warn(
                    "IA indisponível ao classificar support message id={}: {}",
                    message.getId(),
                    ex.getMessage()
            );
            message.markPendingClassification(null);
        } catch (RuntimeException ex) {
            // Qualquer falha inesperada do adapter: preserva a mensagem.
            log.warn(
                    "Falha inesperada na classificação da support message id={}",
                    message.getId(),
                    ex
            );
            message.markPendingClassification(null);
        }
    }

    private static void validateCreate(CreateSupportMessageCommand command) {
        if (command.subject() == null || command.subject().isBlank()) {
            throw new IllegalArgumentException("subject é obrigatório");
        }
        if (command.message() == null || command.message().isBlank()) {
            throw new IllegalArgumentException("message é obrigatório");
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
