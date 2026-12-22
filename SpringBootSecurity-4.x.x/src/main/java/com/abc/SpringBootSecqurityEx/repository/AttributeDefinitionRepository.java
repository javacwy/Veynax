package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.AttributeDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AttributeDefinitionRepository extends JpaRepository<AttributeDefinition,Long>{List<AttributeDefinition> findByCategoryIdOrderByDisplayOrderAsc(Long categoryId);}
