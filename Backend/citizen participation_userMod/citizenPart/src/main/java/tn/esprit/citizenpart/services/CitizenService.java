package tn.esprit.citizenpart.services;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.citizenpart.dto.CitizenProfileRequest;
import tn.esprit.citizenpart.dto.CitizenProfileResponse;
import tn.esprit.citizenpart.models.Citizen;
import tn.esprit.citizenpart.repositories.CitizenRepository;

@Service
@Transactional(readOnly = true)
public class CitizenService {

    private final CitizenRepository repository;

    public CitizenService(CitizenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public CitizenProfileResponse create(String subject, CitizenProfileRequest request) {
        Citizen citizen = new Citizen(subject, request.fullName(), request.email());
        updateFields(citizen, request);
        try {
            return toResponse(repository.saveAndFlush(citizen));
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException constraint
                    && "23505".equals(constraint.getSQLState())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A citizen profile already exists");
            }
            throw exception;
        }
    }

    public CitizenProfileResponse get(Long id, String subject) {
        return toResponse(findOwnedProfile(id, subject));
    }

    @Transactional
    public CitizenProfileResponse update(Long id, String subject, CitizenProfileRequest request) {
        Citizen citizen = findOwnedProfile(id, subject);
        updateFields(citizen, request);
        return toResponse(citizen);
    }

    private Citizen findOwnedProfile(Long id, String subject) {
        return repository.findByIdAndAuthUserId(id, subject)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Citizen profile not found"));
    }

    private void updateFields(Citizen citizen, CitizenProfileRequest request) {
        citizen.setFullName(request.fullName());
        citizen.setEmail(request.email());
        citizen.setPhone(request.phone());
        citizen.setAddress(request.address());
        citizen.setNeighborhood(request.neighborhood());
    }

    private CitizenProfileResponse toResponse(Citizen citizen) {
        return new CitizenProfileResponse(citizen.getId(), citizen.getFullName(), citizen.getEmail(),
                citizen.getPhone(), citizen.getAddress(), citizen.getNeighborhood(), citizen.getCreatedAt());
    }
}
