package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.entity.Department;
import com.abc.SpringBootSecqurityEx.entity.RequisitionSequence;
import com.abc.SpringBootSecqurityEx.repository.DepartmentRepository;
import com.abc.SpringBootSecqurityEx.repository.EmployeeRepository;
import com.abc.SpringBootSecqurityEx.repository.RequisitionSequenceRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the requisition number sequence and the department master from data
 * that already exists (employee departments). Additive only - employee
 * records are not modified.
 */
@Component
public class RequisitionDataInitializer implements ApplicationRunner {
    private final RequisitionSequenceRepository sequenceRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public RequisitionDataInitializer(RequisitionSequenceRepository sequenceRepository,
                                      DepartmentRepository departmentRepository,
                                      EmployeeRepository employeeRepository) {
        this.sequenceRepository = sequenceRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!sequenceRepository.existsById(RequisitionSequence.SINGLETON_ID)) {
            try {
                sequenceRepository.saveAndFlush(
                        new RequisitionSequence(RequisitionSequence.SINGLETON_ID, 1L));
            } catch (DataIntegrityViolationException ignored) {
                // Another node initialized it first.
            }
        }

        List<String> departments = employeeRepository.findDistinctDepartments();
        for (String name : departments) {
            if (!departmentRepository.existsByNameIgnoreCase(name)) {
                try {
                    String base = name.toUpperCase().replaceAll("[^A-Z0-9]", "");
                    if (base.isEmpty()) base = "DEPT";
                    if (base.length() > 20) base = base.substring(0, 20);
                    String code = base;
                    int suffix = 1;
                    while (departmentRepository.existsByCodeIgnoreCase(code)) {
                        code = base + "-" + (++suffix);
                    }
                    departmentRepository.save(Department.builder()
                            .name(name)
                            .code(code)
                            .description("Seeded from employee records")
                            .active(true)
                            .build());
                } catch (DataIntegrityViolationException ignored) {
                    // Concurrent initialization - the department exists already.
                }
            }
        }
    }
}
