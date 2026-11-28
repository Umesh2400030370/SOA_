package com.emergency.response.repository;

import com.emergency.response.model.ResponseHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ResponseHistoryRepository extends JpaRepository<ResponseHistory, Long> {
    List<ResponseHistory> findByResponseIdOrderByChangedAtDesc(Long responseId);
    void deleteByResponseId(Long responseId);
}
