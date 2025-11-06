package com.infinum.technical.marketplace.repository;

import com.infinum.technical.marketplace.model.Advertisement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AdRepository extends JpaRepository<Advertisement, UUID>, JpaSpecificationExecutor<Advertisement> {
    @Query("SELECT a FROM Advertisement a LEFT JOIN FETCH a.images LEFT JOIN FETCH a.category WHERE a.id = :id")
    Optional<Advertisement> findByIdWithImages(@Param("id") UUID id);


    @Query("SELECT DISTINCT a FROM Advertisement a LEFT JOIN FETCH a.user WHERE a.expiresAt < :expiresAt AND a.notificationSent = false")
    List<Advertisement> findAdvertisementByExpiresAtBeforeAndNotificationSentFalse(LocalDateTime expiresAt);
}
