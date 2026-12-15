package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.PushSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    Optional<PushSubscription> findByEndpoint(String endpoint);

    List<PushSubscription> findByRecipientTypeAndRecipientId(String recipientType, Long recipientId);

    List<PushSubscription> findByRecipientType(String recipientType);
}
