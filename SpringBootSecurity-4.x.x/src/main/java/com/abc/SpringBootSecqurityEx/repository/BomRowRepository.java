package com.abc.SpringBootSecqurityEx.repository;


import com.abc.SpringBootSecqurityEx.entity.BomRow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface BomRowRepository extends JpaRepository<BomRow, Long> {
    @Query("select b from BomRow b where b.parentPart.id = :id order by b.level asc, b.componentPart.partCode asc")
    List<BomRow> findByParentPartId(@Param("id") Long parentPartId);
    @Query("select b from BomRow b where b.parentVehicleModel.modelCode = :code order by b.level asc, b.componentPart.partCode asc")
    List<BomRow> findByParentModelCode(@Param("code") String modelCode);
    @Query("select b from BomRow b where b.parentPart.id = :id")
    List<BomRow> findDirectByParentPartId(@Param("id") Long parentPartId);
    @Query("select b from BomRow b where b.parentVehicleModel.modelCode = :code")
    List<BomRow> findDirectByParentModelCode(@Param("code") String modelCode);
    boolean existsByParentPart_Id(Long partId);
    boolean existsByComponentPart_Id(Long partId);
    List<BomRow> findByComponentPart_Id(Long partId);
}
