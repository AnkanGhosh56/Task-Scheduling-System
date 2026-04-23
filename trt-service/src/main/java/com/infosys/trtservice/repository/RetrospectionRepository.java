package com.infosys.trtservice.repository;

import com.infosys.trtservice.model.Retrospection;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RetrospectionRepository extends JpaRepository<Retrospection, Long> {
}
