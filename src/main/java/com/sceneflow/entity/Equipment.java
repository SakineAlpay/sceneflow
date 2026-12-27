package com.sceneflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name="project_equipment")
@Getter @Setter
public class Equipment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional=false, fetch=FetchType.LAZY)
    @JoinColumn(name="film_project_id", nullable=false)
    @OnDelete(action=OnDeleteAction.CASCADE)
    private FilmProject filmProject;
    @Column(nullable=false,length=120)
    private String name;
    @Column(nullable=false)
    private int quantity;
    @Column(nullable=false,length=40)
    private String status;
}
