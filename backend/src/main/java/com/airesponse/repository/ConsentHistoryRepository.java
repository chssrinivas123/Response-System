package com.airesponse.repository;

import com.airesponse.entity.ConsentHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentHistoryRepository extends JpaRepository<ConsentHistory, Long> {
}
