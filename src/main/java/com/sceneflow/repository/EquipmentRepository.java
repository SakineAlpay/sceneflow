package com.sceneflow.repository;

import com.sceneflow.entity.Equipment;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentRepository extends JpaRepository<Equipment,Long> {
    List<Equipment> findByFilmProjectIdOrderByIdDesc(Long projectId);
    Optional<Equipment> findByIdAndFilmProjectId(Long id,Long projectId);
}
