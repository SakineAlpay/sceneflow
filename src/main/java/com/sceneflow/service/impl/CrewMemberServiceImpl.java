package com.sceneflow.service.impl;

import com.sceneflow.dto.CrewMemberRequest;
import com.sceneflow.entity.CrewMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.repository.CrewMemberRepository;
import com.sceneflow.service.CrewMemberService;
import com.sceneflow.service.FilmProjectService;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CrewMemberServiceImpl implements CrewMemberService {

    private final CrewMemberRepository crewMemberRepository;
    private final FilmProjectService filmProjectService;
    private final Validator validator;

    @Override
    @Transactional
    public CrewMember createCrewMember(Long projectId,
                                       CrewMemberRequest request,
                                       String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateRequest(request);

        CrewMember crewMember = CrewMember.builder()
                .filmProject(project)
                .build();

        updateFields(crewMember, request);

        return crewMemberRepository.save(crewMember);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CrewMember> getCrewMembers(Long projectId,
                                           String email) {

        filmProjectService.getProjectById(projectId, email);

        return crewMemberRepository
                .findByFilmProjectIdOrderByFullNameAsc(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public CrewMember getCrewMemberById(Long projectId,
                                        Long crewMemberId,
                                        String email) {

        filmProjectService.getProjectById(projectId, email);

        return crewMemberRepository
                .findByIdAndFilmProjectId(crewMemberId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ekip üyesi bulunamadı."));
    }

    @Override
    @Transactional
    public CrewMember updateCrewMember(Long projectId,
                                       Long crewMemberId,
                                       CrewMemberRequest request,
                                       String email) {

        CrewMember crewMember = getCrewMemberById(
                projectId, crewMemberId, email);

        validateRequest(request);

        updateFields(crewMember, request);

        return crewMemberRepository.save(crewMember);
    }

    @Override
    @Transactional
    public void deleteCrewMember(Long projectId,
                                 Long crewMemberId,
                                 String email) {

        CrewMember crewMember = getCrewMemberById(
                projectId, crewMemberId, email);

        crewMemberRepository.delete(crewMember);
    }

    private void updateFields(CrewMember crewMember,
                              CrewMemberRequest request) {

        crewMember.setFullName(request.getFullName().trim());
        crewMember.setDepartment(request.getDepartment());
        crewMember.setPosition(request.getPosition().trim());
        crewMember.setEmail(normalize(request.getEmail()));
        crewMember.setPhone(normalize(request.getPhone()));
        crewMember.setDailyRate(request.getDailyRate());
        crewMember.setStatus(request.getStatus());
        crewMember.setNotes(normalize(request.getNotes()));
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private void validateRequest(CrewMemberRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Ekip üyesi bilgileri boş olamaz.");
        }

        Set<ConstraintViolation<CrewMemberRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(
                    violations.iterator().next().getMessage());
        }
    }
}