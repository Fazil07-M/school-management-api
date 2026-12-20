package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.DepartmentRequest;
import az.iktex.organization.structure.testders.dto.response.DepartmentResponse;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;

    // Yeni şöbə yaradır.
    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {

        if (departmentRepository.existsByName(request.name())) {
            throw new AlreadyExistsException(ErrorCode.DEPARTMENT_ALREADY_EXISTS, request.name());
        }

        Department department = departmentMapper.toEntity(request);

        Department savedDepartment = departmentRepository.save(department);

        return departmentMapper.toResponse(savedDepartment);
    }

    // ID üzrə şöbəni tapır.
    public DepartmentResponse getDepartmentById(Long id) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));

        return departmentMapper.toResponse(department);
    }

    // Şöbəni işçiləri ilə birlikdə tapır.
    public Department getDepartmentWithEmployees(Long id) {

        return departmentRepository.findByIdWithEmployees(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));
    }

    // Bütün şöbələri qaytarır.
    public List<DepartmentResponse> getAllDepartments() {

        return departmentMapper.toResponseList(
                departmentRepository.findAll());
    }

    // İşçisi olmayan şöbələri qaytarır.
    public List<DepartmentResponse> getDepartmentsWithoutEmployees() {

        return departmentMapper.toResponseList(
                departmentRepository.findByEmployeesIsEmpty());
    }

    // Şöbə məlumatlarını yeniləyir.
    @Transactional
    public DepartmentResponse updateDepartment(
            Long id, DepartmentRequest request) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));

        if (departmentRepository.existsByName(request.name())
                && !department.getName().equals(request.name())) {
            throw new AlreadyExistsException(
                    ErrorCode.DEPARTMENT_NAME_USED, request.name());
        }

        departmentMapper.updateEntity(request, department);

        return departmentMapper.toResponse(department);
    }

    // İşçisi olan şöbənin silinməsinə icazə vermir.
    @Transactional
    public void deleteDepartment(Long id) {

        Department department = departmentRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));

        if (!department.getEmployees().isEmpty()) {
            throw new BusinessException(
                    ErrorCode.DEPARTMENT_HAS_EMPLOYEES, id);
        }

        departmentRepository.delete(department);
    }
}