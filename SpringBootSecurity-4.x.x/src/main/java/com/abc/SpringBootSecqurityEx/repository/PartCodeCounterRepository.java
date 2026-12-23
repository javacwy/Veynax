package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.PartCodeCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface PartCodeCounterRepository extends JpaRepository<PartCodeCounter,Long>{
 @Modifying
 @Query(value="insert into part_code_counter (category_prefix,type_code,next_number) values (:prefix,:type,1) on conflict (category_prefix,type_code) do nothing", nativeQuery=true)
 int createIfAbsent(@Param("prefix") String prefix,@Param("type") String type);
 Optional<PartCodeCounter> findByCategoryPrefixAndTypeCode(String categoryPrefix,String typeCode);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from PartCodeCounter c where c.categoryPrefix=:prefix and c.typeCode=:type") Optional<PartCodeCounter> lock(@Param("prefix") String prefix,@Param("type") String type);
}
