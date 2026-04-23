package com.infosys.trtservice.repository;

import com.infosys.trtservice.model.SprintBacklog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SprintBacklogRepository extends JpaRepository<SprintBacklog, Long> {
    boolean existsByUsIdAndTaskId(String usId, String taskId);
    List<SprintBacklog> findByUsId(String usId);
}
