
package com.gestaofinanceira.modules.support;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> sendSupport(
            @Valid @RequestBody SupportRequest request,
            Authentication authentication
    ) {

        String userEmail = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                ? authentication.getName()
                : null;

        supportService.sendSupport(request, userEmail);

        return ResponseEntity.ok(Map.of(
                "message",
                "Mensagem enviada com sucesso! Obrigado pelo contato."
        ));
    }
}
