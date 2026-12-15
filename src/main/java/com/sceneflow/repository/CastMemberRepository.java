package com.sceneflow.repository;

import com.sceneflow.entity.CastMember;
import com.sceneflow.enums.CastStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CastMemberRepository
        extends JpaRepository<CastMember, Long> {

    List<CastMember> findByFilmProjectIdOrderByFullNameAsc(
            Long filmProjectId);

    Optional<CastMember> findByIdAndFilmProjectId(
            Long id, Long filmProjectId);

    long countByFilmProjectId(Long filmProjectId);

    long countByFilmProjectIdAndStatus(
            Long filmProjectId, CastStatus status);
}