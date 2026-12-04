package tn.esprit.citizenpart.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "citizens", uniqueConstraints =
        @UniqueConstraint(name = "uk_citizens_auth_user", columnNames = "auth_user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Citizen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Keycloak subject (sub) from the configured issuer.
    @Column(name = "auth_user_id", nullable = false, updatable = false)
    private String authUserId;

    @Setter
    @Column(nullable = false)
    private String fullName;

    @Setter
    @Column(nullable = false)
    private String email;

    @Setter
    private String phone;

    @Setter
    private String address;

    @Setter
    private String neighborhood;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Citizen(String authUserId, String fullName, String email) {
        this.authUserId = authUserId;
        this.fullName = fullName;
        this.email = email;
    }
}
