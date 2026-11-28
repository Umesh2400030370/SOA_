package com.emergency.response.repository;

import com.emergency.response.model.Response;
import com.emergency.response.model.ResponseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ResponseRepository extends JpaRepository<Response, Long>, JpaSpecificationExecutor<Response> {

    boolean existsByResourceIdAndResponseStatusIn(Long resourceId, Collection<ResponseStatus> statuses);

    boolean existsByIncidentIdAndResponseStatusIn(Long incidentId, Collection<ResponseStatus> statuses);

    boolean existsByIncidentIdAndResourceIdAndResponseStatusIn(Long incidentId, Long resourceId, Collection<ResponseStatus> statuses);

    boolean existsByResourceIdAndResponseStatusInAndResponseIdNot(Long resourceId, Collection<ResponseStatus> statuses, Long responseId);

    List<Response> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);

    List<Response> findByResourceIdOrderByCreatedAtDesc(Long resourceId);
}
