package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.PartCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface PartCategoryRepository extends JpaRepository<PartCategory,Long>{ List<PartCategory> findAllByActiveTrueOrderBySortOrderAscNameAsc(); Optional<PartCategory> findByPrefixIgnoreCase(String prefix); }
