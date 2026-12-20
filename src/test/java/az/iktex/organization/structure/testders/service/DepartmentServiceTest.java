package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.DepartmentRequest;
import az.iktex.organization.structure.testders.dto.response.DepartmentResponse;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    // --- createDepartment ---

    @Test
    void createDepartment_success() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(req.name()).thenReturn("IT");

        Department entity = new Department();
        Department saved = new Department();
        DepartmentResponse expected = mock(DepartmentResponse.class);

        when(departmentRepository.existsByName("IT")).thenReturn(false);
        when(departmentMapper.toEntity(req)).thenReturn(entity);
        when(departmentRepository.save(entity)).thenReturn(saved);
        when(departmentMapper.toResponse(saved)).thenReturn(expected);

        DepartmentResponse result = departmentService.createDepartment(req);

        assertSame(expected, result);
        verify(departmentRepository).save(entity);
    }

    @Test
    void createDepartment_alreadyExists_throws() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(req.name()).thenReturn("IT");
        when(departmentRepository.existsByName("IT")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> departmentService.createDepartment(req));
        assertEquals(ErrorCode.DEPARTMENT_ALREADY_EXISTS, ex.getErrorCode());
        verify(departmentRepository, never()).save(any());
    }

    // --- getDepartmentById ---

    @Test
    void getDepartmentById_success() {
        Department dept = new Department();
        DepartmentResponse expected = mock(DepartmentResponse.class);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(departmentMapper.toResponse(dept)).thenReturn(expected);

        assertSame(expected, departmentService.getDepartmentById(1L));
    }

    @Test
    void getDepartmentById_notFound_throws() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> departmentService.getDepartmentById(1L));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    // --- getDepartmentWithEmployees ---

    @Test
    void getDepartmentWithEmployees_success() {
        Department dept = new Department();
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.of(dept));

        assertSame(dept, departmentService.getDepartmentWithEmployees(1L));
    }

    @Test
    void getDepartmentWithEmployees_notFound_throws() {
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> departmentService.getDepartmentWithEmployees(1L));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    // --- getAllDepartments ---

    @Test
    void getAllDepartments_returnsMappedList() {
        List<Department> entities = List.of(new Department());
        List<DepartmentResponse> expected = List.of(mock(DepartmentResponse.class));
        when(departmentRepository.findAll()).thenReturn(entities);
        when(departmentMapper.toResponseList(entities)).thenReturn(expected);

        assertSame(expected, departmentService.getAllDepartments());
    }

    // --- getDepartmentsWithoutEmployees ---

    @Test
    void getDepartmentsWithoutEmployees_returnsMappedList() {
        List<Department> entities = List.of(new Department());
        List<DepartmentResponse> expected = List.of(mock(DepartmentResponse.class));
        when(departmentRepository.findByEmployeesIsEmpty()).thenReturn(entities);
        when(departmentMapper.toResponseList(entities)).thenReturn(expected);

        assertSame(expected, departmentService.getDepartmentsWithoutEmployees());
    }

    // --- updateDepartment ---

    @Test
    void updateDepartment_notFound_throws() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> departmentService.updateDepartment(1L, req));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateDepartment_nameAlreadyUsedByAnother_throws() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(req.name()).thenReturn("HR");

        Department existing = new Department();
        existing.setName("IT");

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.existsByName("HR")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> departmentService.updateDepartment(1L, req));
        assertEquals(ErrorCode.DEPARTMENT_NAME_USED, ex.getErrorCode());
        verify(departmentMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateDepartment_sameName_success() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(req.name()).thenReturn("IT");

        Department existing = new Department();
        existing.setName("IT");
        DepartmentResponse expected = mock(DepartmentResponse.class);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.existsByName("IT")).thenReturn(true);
        when(departmentMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, departmentService.updateDepartment(1L, req));
        verify(departmentMapper).updateEntity(req, existing);
    }

    @Test
    void updateDepartment_newUniqueName_success() {
        DepartmentRequest req = mock(DepartmentRequest.class);
        when(req.name()).thenReturn("Finance");

        Department existing = new Department();
        existing.setName("IT");
        DepartmentResponse expected = mock(DepartmentResponse.class);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.existsByName("Finance")).thenReturn(false);
        when(departmentMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, departmentService.updateDepartment(1L, req));
        verify(departmentMapper).updateEntity(req, existing);
    }

    // --- deleteDepartment ---

    @Test
    void deleteDepartment_notFound_throws() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> departmentService.deleteDepartment(1L));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteDepartment_hasEmployees_throws() {
        Department dept = new Department();
        dept.setEmployees(List.of(new Employee()));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> departmentService.deleteDepartment(1L));
        assertEquals(ErrorCode.DEPARTMENT_HAS_EMPLOYEES, ex.getErrorCode());
        verify(departmentRepository, never()).delete(any());
    }

    @Test
    void deleteDepartment_success() {
        Department dept = new Department();
        dept.setEmployees(List.of());
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));

        departmentService.deleteDepartment(1L);

        verify(departmentRepository).delete(dept);
    }
}