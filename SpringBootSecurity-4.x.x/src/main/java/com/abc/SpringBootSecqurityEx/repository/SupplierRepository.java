package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Supplier> {
    boolean existsByCode(String code);
    boolean existsByCodeIgnoreCase(String code);
    java.util.Optional<Supplier> findByCodeIgnoreCase(String code);

    long countByStatusIgnoreCase(String status);
}
