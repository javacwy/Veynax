package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PpeCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PpeCheckRepository extends JpaRepository<PpeCheck, Long> {
    Page<PpeCheck> findByAreaContainingIgnoreCase(String area, Pageable pageable);
}
