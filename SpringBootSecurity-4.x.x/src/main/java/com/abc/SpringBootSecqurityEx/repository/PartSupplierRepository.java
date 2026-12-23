package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.PartSupplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PartSupplierRepository extends JpaRepository<PartSupplier, Long> {
    List<PartSupplier> findByPart_IdOrderByPreferredDescIdAsc(Long partId);
}
