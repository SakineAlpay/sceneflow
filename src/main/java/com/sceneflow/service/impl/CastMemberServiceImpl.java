package com.sceneflow.service.impl;

import com.sceneflow.dto.CastMemberRequest;
import com.sceneflow.entity.CastMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.repository.CastMemberRepository;
import com.sceneflow.service.CastMemberService;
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
public class CastMemberServiceImpl implements CastMemberService {

    private final CastMemberRepository castMemberRepository;
    private final FilmProjectService filmProjectService;
    private final Validator validator;

    @Override
    @Transactional
    public CastMember createCastMember(Long projectId,
                                       CastMemberRequest request,
                                       String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateRequest(request);

        CastMember castMember = CastMember.builder()
                .filmProject(project)
                .build();

        updateFields(castMember, request);

        return castMemberRepository.save(castMember);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CastMember> getCastMembers(Long projectId,
                                           String email) {

        filmProjectService.getProjectById(projectId, email);

        return castMemberRepository
                .findByFilmProjectIdOrderByFullNameAsc(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public CastMember getCastMemberById(Long projectId,
                                        Long castMemberId,
                                        String email) {

        filmProjectService.getProjectById(projectId, email);

        return castMemberRepository
                .findByIdAndFilmProjectId(castMemberId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Oyuncu bulunamadı."));
    }

    @Override
    @Transactional
    public CastMember updateCastMember(Long projectId,
                                       Long castMemberId,
                                       CastMemberRequest request,
                                       String email) {

        CastMember castMember = getCastMemberById(
                projectId, castMemberId, email);

        validateRequest(request);

        updateFields(castMember, request);

        return castMemberRepository.save(castMember);
    }

    @Override
    @Transactional
    public void deleteCastMember(Long projectId,
                                 Long castMemberId,
                                 String email) {

        CastMember castMember = getCastMemberById(
                projectId, castMemberId, email);

        castMemberRepository.delete(castMember);
    }

    private void updateFields(CastMember castMember,
                              CastMemberRequest request) {

        castMember.setFullName(request.getFullName().trim());
        castMember.setCharacterName(request.getCharacterName().trim());
        castMember.setEmail(normalize(request.getEmail()));
        castMember.setPhone(normalize(request.getPhone()));
        castMember.setDailyRate(request.getDailyRate());
        castMember.setStatus(request.getStatus());
        castMember.setNotes(normalize(request.getNotes()));
    }

    private String normalize(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private void validateRequest(CastMemberRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Oyuncu bilgileri boş olamaz.");
        }

        Set<ConstraintViolation<CastMemberRequest>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(
                    violations.iterator().next().getMessage());
        }
    }
}