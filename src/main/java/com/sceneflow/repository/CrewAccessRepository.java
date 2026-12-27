package com.sceneflow.repository;

import com.sceneflow.entity.CrewAccess;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CrewAccessRepository extends JpaRepository<CrewAccess,Long> {
    List<CrewAccess> findByAccountIdOrderByIdDesc(Long accountId);
    List<CrewAccess> findByCastMemberId(Long id);
    List<CrewAccess> findByCrewMemberId(Long id);
}
