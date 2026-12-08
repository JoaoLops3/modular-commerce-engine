package org.example.projeto.support.api;

import jakarta.validation.Valid;
import java.util.List;
import org.example.projeto.support.application.CreateSupportMessageCommand;
import org.example.projeto.support.application.SupportMessageService;
import org.example.projeto.support.domain.SupportMessage;
import org.example.projeto.support.domain.SupportMessageStatus;
import org.example.projeto.support.domain.SupportPriority;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support/messages")
public class SupportMessageController {

    private final SupportMessageService supportMessageService;

    public SupportMessageController(SupportMessageService supportMessageService) {
        this.supportMessageService = supportMessageService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupportMessageResponse create(@Valid @RequestBody CreateSupportMessageRequest request) {
        SupportMessage created = supportMessageService.create(new CreateSupportMessageCommand(
                request.customerId(),
                request.email(),
                request.subject(),
                request.message()
        ));
        return SupportMessageResponse.from(created);
    }

    @GetMapping
    public List<SupportMessageResponse> list(
            @RequestParam(required = false) SupportMessageStatus status,
            @RequestParam(required = false) SupportPriority priority
    ) {
        return supportMessageService.list(status, priority).stream()
                .map(SupportMessageResponse::from)
                .toList();
    }

    @PostMapping("/{id}/reclassify")
    public SupportMessageResponse reclassify(@PathVariable Long id) {
        return SupportMessageResponse.from(supportMessageService.reclassify(id));
    }
}
