package com.abc.SpringBootSecqurityEx.service;

import com.abc.SpringBootSecqurityEx.dtos.RequisitionDtos;
import com.abc.SpringBootSecqurityEx.entity.Department;
import com.abc.SpringBootSecqurityEx.enums.ERole;
import com.abc.SpringBootSecqurityEx.enums.NotificationReferenceType;
import com.abc.SpringBootSecqurityEx.enums.NotificationType;
import com.abc.SpringBootSecqurityEx.events.NotificationEvent;
import com.abc.SpringBootSecqurityEx.repository.DepartmentRepository;
import com.abc.SpringBootSecqurityEx.repository.EmployeeRepository;
import com.abc.SpringBootSecqurityEx.repository.PurchaseRequisitionRepository;
import com.abc.SpringBootSecqurityEx.util.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {
    private final DepartmentRepository departmentRepository;
    private final PurchaseRequisitionRepository requisitionRepository;
    private final EmployeeRepository employeeRepository;
    private final ApplicationEventPublisher eventPublisher;

    public DepartmentService(DepartmentRepository departmentRepository,
                             PurchaseRequisitionRepository requisitionRepository,
                             EmployeeRepository employeeRepository,
                             ApplicationEventPublisher eventPublisher) {
        this.departmentRepository = departmentRepository;
        this.requisitionRepository = requisitionRepository;
        this.employeeRepository = employeeRepository;
        this.eventPublisher = eventPublisher;
    }

    /** All departments (inactive included) so admin screens can manage status. */
    public List<RequisitionDtos.DepartmentResponse> findAll() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<RequisitionDtos.DepartmentResponse> findAllActive() {
        return departmentRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RequisitionDtos.DepartmentResponse create(
            RequisitionDtos.DepartmentRequest request) {
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new IllegalStateException("Department already exists: " + name);
        }
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new IllegalStateException("Department code already exists: " + code);
        }
        Department saved = departmentRepository.save(Department.builder()
                .name(name)
                .code(code)
                .description(trimToNull(request.description()))
                .active(request.active() == null || request.active())
                .build());
        return toResponse(saved);
    }

    @Transactional
    public RequisitionDtos.DepartmentResponse update(
            Long id, RequisitionDtos.DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Department not found: " + id));
        boolean wasActive = Boolean.TRUE.equals(department.getActive());
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase();
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalStateException("Department already exists: " + name);
        }
        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new IllegalStateException("Department code already exists: " + code);
        }
        department.setName(name);
        department.setCode(code);
        department.setDescription(trimToNull(request.description()));
        if (request.active() != null) {
            department.setActive(request.active());
        }
        Department saved = departmentRepository.save(department);
        if (wasActive != Boolean.TRUE.equals(saved.getActive())) {
            eventPublisher.publishEvent(NotificationEvent.forRoles(
                    java.util.Set.of(ERole.SUPER_ADMIN, ERole.FACTORY_ADMIN),
                    NotificationType.ADMINISTRATION,
                    "Department " + (Boolean.TRUE.equals(saved.getActive())
                            ? "activated" : "deactivated"),
                    saved.getName() + " is now "
                            + (Boolean.TRUE.equals(saved.getActive())
                            ? "active" : "inactive") + ".",
                    NotificationReferenceType.DEPARTMENT, saved.getId(),
                    "DEPARTMENT_STATUS:" + saved.getId() + ":"
                            + saved.getActive()));
        }
        return toResponse(saved);
    }

    /**
     * Deletion is only allowed when nothing references the department.
     * Administrators should deactivate instead.
     */
    @Transactional
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Department not found: " + id));
        if (requisitionRepository.existsByDepartmentId(id)) {
            throw new IllegalStateException(
                    "Department is referenced by purchase requisitions and cannot be deleted. Deactivate it instead.");
        }
        if (employeeRepository.existsByDepartmentIgnoreCase(department.getName())) {
            throw new IllegalStateException(
                    "Department is referenced by employees and cannot be deleted. Deactivate it instead.");
        }
        departmentRepository.delete(department);
    }

    private RequisitionDtos.DepartmentResponse toResponse(Department department) {
        return new RequisitionDtos.DepartmentResponse(
                department.getId(), department.getName(), department.getCode(),
                department.getDescription(),
                Boolean.TRUE.equals(department.getActive()));
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
