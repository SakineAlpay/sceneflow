package com.sceneflow.repository;

import com.sceneflow.entity.CrewMember;
import com.sceneflow.enums.CrewDepartment;
import com.sceneflow.enums.CrewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CrewMemberRepository
        extends JpaRepository<CrewMember, Long> {

    List<CrewMember> findByFilmProjectIdOrderByFullNameAsc(
            Long filmProjectId);

    Optional<CrewMember> findByIdAndFilmProjectId(
            Long id, Long filmProjectId);

    List<CrewMember> findByFilmProjectIdAndDepartmentOrderByFullNameAsc(
            Long filmProjectId, CrewDepartment department);

    long countByFilmProjectId(Long filmProjectId);

    long countByFilmProjectIdAndStatus(
            Long filmProjectId, CrewStatus status);
}