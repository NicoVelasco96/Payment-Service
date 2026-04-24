package com.tournament.payment.repository;

import com.tournament.payment.model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ISubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByPlayerId(Long playerId);
    boolean existsByPlayerId(Long playerId);
}
