package com.infosys.trtservice.repository;

import com.infosys.trtservice.model.InternMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InternMappingRepository extends JpaRepository<InternMapping, Long> {
    Optional<InternMapping> findByRaw(String raw);
    Optional<InternMapping> findByCleanId(String cleanId);
}

