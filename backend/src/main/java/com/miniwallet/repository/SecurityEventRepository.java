package com.miniwallet.repository;

import com.miniwallet.entity.SecurityEvent;
import com.miniwallet.entity.enums.Severity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, Long> {
    List<SecurityEvent> findAllByOrderByCreatedAtDescIdDesc();
    long countBySeverity(Severity severity);
}
