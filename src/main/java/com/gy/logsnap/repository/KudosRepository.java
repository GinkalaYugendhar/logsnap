package com.gy.logsnap.repository;

import com.gy.logsnap.entity.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface KudosRepository extends JpaRepository<Kudos, Long> {

    @EntityGraph(attributePaths = {"fromEmployee", "toEmployee"})
    List<Kudos> findTop30ByOrderByCreatedAtDesc();

    long countByToEmployeeId(Long employeeId);

    long countByFromEmployeeId(Long employeeId);
}
