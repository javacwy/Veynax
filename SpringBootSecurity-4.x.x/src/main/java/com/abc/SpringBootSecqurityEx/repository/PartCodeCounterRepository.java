package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.PartCodeCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
public interface PartCodeCounterRepository extends JpaRepository<PartCodeCounter,Long>{
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select c from PartCodeCounter c where c.categoryPrefix=:prefix and c.typeCode=:type") Optional<PartCodeCounter> lock(@Param("prefix") String prefix,@Param("type") String type);
}
