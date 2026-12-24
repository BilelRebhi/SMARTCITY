package tn.esprit.citizenpart;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.citizenpart.models.Citizen;
import tn.esprit.citizenpart.models.Consultation;
import tn.esprit.citizenpart.models.ConsultationOption;
import tn.esprit.citizenpart.models.Vote;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:citizenpart-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class CitizenPartApplicationTests {

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void voteRequiresAnOptionFromTheSameConsultationAndIsUniquePerCitizen() {
        LocalDate startDate = LocalDate.of(2026, 11, 21);
        Citizen citizen = new Citizen("keycloak-subject", "Test Citizen", "citizen@example.test");
        Consultation consultation = new Consultation("Park improvements", "Choose an option",
                startDate, startDate.plusDays(7));
        Consultation otherConsultation = new Consultation("Library hours", "Choose an option",
                startDate, startDate.plusDays(7));
        ConsultationOption firstOption = new ConsultationOption(consultation, "Plant trees");
        ConsultationOption secondOption = new ConsultationOption(consultation, "Add benches");
        entityManager.persist(citizen);
        entityManager.persist(consultation);
        entityManager.persist(otherConsultation);
        entityManager.persist(firstOption);
        entityManager.persist(secondOption);

        Vote vote = new Vote(citizen, firstOption);
        entityManager.persist(vote);
        entityManager.flush();
        entityManager.clear();

        Vote savedVote = entityManager.find(Vote.class, vote.getId());
        assertEquals(firstOption.getId(), savedVote.getOption().getId());
        assertEquals(consultation.getId(), savedVote.getConsultation().getId());

        String insertVote = """
                INSERT INTO votes (citizen_id, option_id, consultation_id, voted_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """;
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(insertVote, citizen.getId(), secondOption.getId(), consultation.getId()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(insertVote, citizen.getId(), firstOption.getId(), otherConsultation.getId()));
    }

}
