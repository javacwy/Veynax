package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    boolean existsByEmployeeCode(String employeeCode);

    @Query("""
            select distinct e.department from Employee e
            where e.department is not null and trim(e.department) <> ''
            order by e.department
            """)
    List<String> findDistinctDepartments();

    boolean existsByDepartmentIgnoreCase(String department);
}
