package com.infosys.trtservice.repository;

import com.infosys.trtservice.model.StandupMeeting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StandupRepository extends JpaRepository<StandupMeeting, Long> {
}
