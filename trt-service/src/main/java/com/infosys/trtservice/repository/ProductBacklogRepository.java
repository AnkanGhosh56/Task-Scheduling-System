package com.infosys.trtservice.repository;

import com.infosys.trtservice.model.ProductBacklog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface ProductBacklogRepository extends JpaRepository<ProductBacklog, Long> {
    List<ProductBacklog> findByUsId(String usId);
}

