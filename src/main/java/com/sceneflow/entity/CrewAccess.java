package com.sceneflow.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** A membership row has no scene. Each assigned scene has its own additional row. */
@Entity
@Table(name="crew_access", indexes=@Index(name="idx_crew_access_account",columnList="account_id"))
@Getter @Setter @NoArgsConstructor
public class CrewAccess {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY,optional=false)
    @JoinColumn(name="account_id",nullable=false)
    @OnDelete(action=OnDeleteAction.CASCADE)
    private User account;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="cast_member_id")
    @OnDelete(action=OnDeleteAction.CASCADE)
    private CastMember castMember;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="crew_member_id")
    @OnDelete(action=OnDeleteAction.CASCADE)
    private CrewMember crewMember;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="scene_id")
    @OnDelete(action=OnDeleteAction.CASCADE)
    private Scene scene;
}
