package com.creditcard.system.application.repository;

import com.creditcard.system.application.entity.ApplicationStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApplicationStatusHistoryRepository
        extends JpaRepository<ApplicationStatusHistory, Long> {

    List<ApplicationStatusHistory> findByApplicationApplicationIdOrderByChangedAtAsc(Long applicationId);
}
