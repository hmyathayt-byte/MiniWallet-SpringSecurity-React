package com.miniwallet.repository;

import com.miniwallet.entity.PlatformProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PlatformProfileRepository extends JpaRepository<PlatformProfile, Long> {

    @Query("SELECT p FROM PlatformProfile p JOIN FETCH p.owner")
    Optional<PlatformProfile> findFirstWithOwner();
}
