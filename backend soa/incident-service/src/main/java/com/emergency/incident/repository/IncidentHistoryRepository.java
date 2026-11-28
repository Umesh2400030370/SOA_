package com.emergency.incident.repository;

import com.emergency.incident.model.IncidentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IncidentHistoryRepository extends JpaRepository<IncidentHistory, Long> {
    List<IncidentHistory> findByIncidentIdOrderByChangedAtDesc(Long incidentId);
    void deleteByIncidentId(Long incidentId);
}
