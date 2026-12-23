package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PartCompatibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartCompatibilityRepository extends JpaRepository<PartCompatibility, Long> {
    List<PartCompatibility> findByPart_IdOrderByModelYearDescIdAsc(Long partId);
}
