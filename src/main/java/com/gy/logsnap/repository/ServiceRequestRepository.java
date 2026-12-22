package com.gy.logsnap.repository;

import com.gy.logsnap.entity.RequestStatus;
import com.gy.logsnap.entity.RequestType;
import com.gy.logsnap.entity.ServiceRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    @EntityGraph(attributePaths = "employee")
    List<ServiceRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    @EntityGraph(attributePaths = "employee")
    List<ServiceRequest> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "employee")
    List<ServiceRequest> findByStatusOrderByCreatedAtDesc(RequestStatus status);

    @EntityGraph(attributePaths = "employee")
    List<ServiceRequest> findByRequestTypeOrderByCreatedAtDesc(RequestType type);

    long countByStatusIn(Collection<RequestStatus> statuses);

    long countByEmployeeIdAndStatusIn(Long employeeId, Collection<RequestStatus> statuses);
}
