package com.sceneflow.service;

import com.sceneflow.dto.CrewMemberRequest;
import com.sceneflow.entity.CrewMember;

import java.util.List;

public interface CrewMemberService {

    CrewMember createCrewMember(Long projectId,
                                CrewMemberRequest request,
                                String email);

    List<CrewMember> getCrewMembers(Long projectId,
                                    String email);

    CrewMember getCrewMemberById(Long projectId,
                                 Long crewMemberId,
                                 String email);

    CrewMember updateCrewMember(Long projectId,
                                Long crewMemberId,
                                CrewMemberRequest request,
                                String email);

    void deleteCrewMember(Long projectId,
                          Long crewMemberId,
                          String email);
}