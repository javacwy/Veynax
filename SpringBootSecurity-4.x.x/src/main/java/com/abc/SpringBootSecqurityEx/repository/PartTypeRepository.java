package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.PartType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface PartTypeRepository extends JpaRepository<PartType,Long>{ List<PartType> findByCategoryIdAndActiveTrueOrderByCodeAsc(Long categoryId); Optional<PartType> findByCategoryIdAndCodeIgnoreCase(Long categoryId,String code); }
