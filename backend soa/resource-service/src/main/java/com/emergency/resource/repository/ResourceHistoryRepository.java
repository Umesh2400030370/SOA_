package com.emergency.resource.repository;

import com.emergency.resource.model.ResourceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResourceHistoryRepository extends JpaRepository<ResourceHistory, Long> {
    List<ResourceHistory> findByResourceIdOrderByChangedAtDesc(Long resourceId);
    void deleteByResourceId(Long resourceId);
}
