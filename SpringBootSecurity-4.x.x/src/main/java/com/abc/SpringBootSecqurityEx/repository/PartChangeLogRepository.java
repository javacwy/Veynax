package com.abc.SpringBootSecqurityEx.repository;
import com.abc.SpringBootSecqurityEx.entity.PartChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PartChangeLogRepository extends JpaRepository<PartChangeLog,Long>{List<PartChangeLog> findByPartIdOrderByChangedAtDesc(Long partId);}
