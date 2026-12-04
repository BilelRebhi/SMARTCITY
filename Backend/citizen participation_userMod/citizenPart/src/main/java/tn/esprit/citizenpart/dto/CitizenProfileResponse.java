package tn.esprit.citizenpart.dto;

import java.time.LocalDateTime;

public record CitizenProfileResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String address,
        String neighborhood,
        LocalDateTime createdAt
) {
}
