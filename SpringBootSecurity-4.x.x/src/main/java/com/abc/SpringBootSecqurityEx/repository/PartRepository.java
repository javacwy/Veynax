package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.Part;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;

import java.util.Optional;

@Repository
public interface PartRepository extends JpaRepository<Part, Long> {
    long countByStatusIgnoreCase(String status);
    long countByPartCategory_NameIgnoreCase(String name);
    @Query("select count(p) from Part p where upper(p.status) <> 'ACTIVE'")
    long countInactive();
    boolean existsByPartCode(String partCode);
    boolean existsByPartCodeIgnoreCase(String partCode);
    Optional<Part> findByPartCodeIgnoreCase(String partCode);

    @Query("""
    SELECT p FROM Part p
    WHERE
        (
            CAST(:search AS string) IS NULL
            OR LOWER(p.partCode) LIKE LOWER(
                CONCAT('%', CAST(:search AS string), '%')
            )
            OR LOWER(p.name) LIKE LOWER(
                CONCAT('%', CAST(:search AS string), '%')
            )
            OR LOWER(COALESCE(p.description, '')) LIKE LOWER(
                CONCAT('%', CAST(:search AS string), '%')
            )
        )
        AND
        (
            CAST(:category AS string) IS NULL
            OR LOWER(p.category) = LOWER(CAST(:category AS string))
        )
        AND
        (
            CAST(:status AS string) IS NULL
            OR LOWER(p.status) = LOWER(CAST(:status AS string))
        )
    """)
    Page<Part> search(
            @Param("search") String search,
            @Param("category") String category,
            @Param("status") String status,
            Pageable pageable
    );

    @Query("""
    SELECT p FROM Part p
    WHERE (CAST(:search AS string) IS NULL
        OR LOWER(p.partCode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
        OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
        OR LOWER(COALESCE(p.description, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
      AND (CAST(:categoryName AS string) IS NULL
        OR LOWER(COALESCE(p.partCategory.name, '')) = LOWER(CAST(:categoryName AS string)))
      AND (CAST(:status AS string) IS NULL
        OR LOWER(p.status) = LOWER(CAST(:status AS string)))
    """)
    Page<Part> catalogSearch(@Param("search") String search, @Param("categoryName") String categoryName,
                             @Param("status") String status, Pageable pageable);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Part p where p.id = :id")
    Optional<Part> findPartForUpdateById(@Param("id") Long id);
}
