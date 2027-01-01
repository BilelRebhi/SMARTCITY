package tn.esprit.citizenpart.controllers;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.citizenpart.dto.CitizenProfileRequest;
import tn.esprit.citizenpart.dto.CitizenProfileResponse;
import tn.esprit.citizenpart.services.CitizenService;

import java.net.URI;

@RestController
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
@RequestMapping("/api/citizens")
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SecurityRequirement(name = "keycloak")
public class CitizenController {

    private final CitizenService service;

    public CitizenController(CitizenService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CitizenProfileResponse> create(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CitizenProfileRequest request) {
        CitizenProfileResponse profile = service.create(subject(jwt), request);
        return ResponseEntity.created(URI.create("/api/citizens/" + profile.id())).body(profile);
    }

    @GetMapping("/{id}")
    public CitizenProfileResponse get(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.get(id, subject(jwt));
    }

    @PutMapping("/{id}")
    public CitizenProfileResponse update(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CitizenProfileRequest request) {
        return service.update(id, subject(jwt), request);
    }

    private String subject(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject == null || subject.isBlank() || subject.length() > 255) {
            throw new InvalidBearerTokenException("Token has an invalid subject");
        }
        return subject;
    }
}
