package com.sceneflow.service;

import com.sceneflow.dto.CastMemberRequest;
import com.sceneflow.entity.CastMember;

import java.util.List;

public interface CastMemberService {

    CastMember createCastMember(Long projectId,
                                CastMemberRequest request,
                                String email);

    List<CastMember> getCastMembers(Long projectId,
                                    String email);

    CastMember getCastMemberById(Long projectId,
                                 Long castMemberId,
                                 String email);

    CastMember updateCastMember(Long projectId,
                                Long castMemberId,
                                CastMemberRequest request,
                                String email);

    void deleteCastMember(Long projectId,
                          Long castMemberId,
                          String email);
}