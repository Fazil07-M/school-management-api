package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.EmployeeRequest;
import az.iktex.organization.structure.testders.dto.response.EmployeeResponse;
import az.iktex.organization.structure.testders.entity.AuditStatus;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SalaryService salaryService;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private EmployeeMapper employeeMapper;

    @InjectMocks
    private EmployeeService employeeService;

    private Department createDepartment(Long id) {
        Department d = new Department();
        d.setId(id);
        return d;
    }

    private Employee createEmployee(Long id, String name, String surname, Department dept, BigDecimal salary) {
        Employee e = new Employee();
        e.setId(id);
        e.setName(name);
        e.setSurname(surname);
        e.setDepartment(dept);
        e.setSalary(salary);
        return e;
    }

    // --- createEmployee ---

    @Test
    void createEmployee_departmentNotFound_throws() {
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.departmentId()).thenReturn(1L);
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.createEmployee(req));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createEmployee_alreadyExists_throws() {
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.departmentId()).thenReturn(1L);
        when(req.name()).thenReturn("Ali");
        when(req.surname()).thenReturn("Mammadov");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(createDepartment(1L)));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Mammadov", 1L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> employeeService.createEmployee(req));
        assertEquals(ErrorCode.EMPLOYEE_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void createEmployee_success() {
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.departmentId()).thenReturn(1L);
        when(req.name()).thenReturn("Ali");
        when(req.surname()).thenReturn("Mammadov");

        Department dept = createDepartment(1L);
        Employee entity = new Employee();
        Employee saved = new Employee();
        EmployeeResponse expected = mock(EmployeeResponse.class);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Mammadov", 1L)).thenReturn(false);
        when(employeeMapper.toEntity(req)).thenReturn(entity);
        when(employeeRepository.save(entity)).thenReturn(saved);
        when(employeeMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, employeeService.createEmployee(req));
        assertSame(dept, entity.getDepartment());
    }

    // --- getEmployeeById ---

    @Test
    void getEmployeeById_notFound_throws() {
        when(employeeRepository.findByIdWithDepartment(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.getEmployeeById(1L));
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getEmployeeById_success() {
        Employee emp = new Employee();
        EmployeeResponse expected = mock(EmployeeResponse.class);
        when(employeeRepository.findByIdWithDepartment(1L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(expected);

        assertSame(expected, employeeService.getEmployeeById(1L));
    }

    // --- getAllEmployees ---

    @Test
    void getAllEmployees_returnsList() {
        List<Employee> list = List.of(new Employee());
        List<EmployeeResponse> expected = List.of(mock(EmployeeResponse.class));
        when(employeeRepository.findAll()).thenReturn(list);
        when(employeeMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, employeeService.getAllEmployees());
    }

    // --- getEmployeesByDepartment ---

    @Test
    void getEmployeesByDepartment_departmentNotFound_throws() {
        when(departmentRepository.existsById(1L)).thenReturn(false);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.getEmployeesByDepartment(1L));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getEmployeesByDepartment_success() {
        List<Employee> list = List.of(new Employee());
        List<EmployeeResponse> expected = List.of(mock(EmployeeResponse.class));
        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.findByDepartmentId(1L)).thenReturn(list);
        when(employeeMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, employeeService.getEmployeesByDepartment(1L));
    }

    // --- getEmployeesBySalaryRange ---

    @Test
    void getEmployeesBySalaryRange_nullMin_throws() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> employeeService.getEmployeesBySalaryRange(null, BigDecimal.TEN));
        assertEquals(ErrorCode.EMPLOYEE_SALARY_RANGE, ex.getErrorCode());
    }

    @Test
    void getEmployeesBySalaryRange_nullMax_throws() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> employeeService.getEmployeesBySalaryRange(BigDecimal.ONE, null));
        assertEquals(ErrorCode.EMPLOYEE_SALARY_RANGE, ex.getErrorCode());
    }

    @Test
    void getEmployeesBySalaryRange_minGreaterThanMax_throws() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> employeeService.getEmployeesBySalaryRange(BigDecimal.TEN, BigDecimal.ONE));
        assertEquals(ErrorCode.EMPLOYEE_SALARY_RANGE, ex.getErrorCode());
    }

    @Test
    void getEmployeesBySalaryRange_success() {
        List<Employee> list = List.of(new Employee());
        List<EmployeeResponse> expected = List.of(mock(EmployeeResponse.class));
        when(employeeRepository.findBySalaryBetween(BigDecimal.ONE, BigDecimal.TEN)).thenReturn(list);
        when(employeeMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, employeeService.getEmployeesBySalaryRange(BigDecimal.ONE, BigDecimal.TEN));
    }

    // --- getAverageSalary ---

    @Test
    void getAverageSalary_null_returnsZero() {
        when(employeeRepository.findAverageSalary()).thenReturn(null);
        assertEquals(BigDecimal.ZERO, employeeService.getAverageSalary());
    }

    @Test
    void getAverageSalary_value_returnsBigDecimal() {
        when(employeeRepository.findAverageSalary()).thenReturn(1500.5);
        assertEquals(BigDecimal.valueOf(1500.5), employeeService.getAverageSalary());
    }

    // --- raiseSalaryReadCommitted ---

    @Test
    void raiseSalaryReadCommitted_notFound_throws() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.raiseSalaryReadCommitted(1L, BigDecimal.TEN, 0L));
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void raiseSalaryReadCommitted_success() {
        Employee emp = createEmployee(1L, "A", "B", createDepartment(1L), new BigDecimal("1000"));
        EmployeeResponse expected = mock(EmployeeResponse.class);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(expected);

        assertSame(expected, employeeService.raiseSalaryReadCommitted(1L, new BigDecimal("200"), 0L));
        assertEquals(new BigDecimal("1200"), emp.getSalary());
    }

    @Test
    void raiseSalaryReadCommitted_interrupted_throwsIllegalState() {
        Employee emp = createEmployee(1L, "A", "B", createDepartment(1L), new BigDecimal("1000"));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

        Thread.currentThread().interrupt();
        try {
            assertThrows(IllegalStateException.class,
                    () -> employeeService.raiseSalaryReadCommitted(1L, BigDecimal.TEN, 50L));
        } finally {
            Thread.interrupted(); // clear interrupt flag
        }
    }

    // --- raiseSalaryRepeatableRead ---

    @Test
    void raiseSalaryRepeatableRead_notFound_throws() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.raiseSalaryRepeatableRead(1L, BigDecimal.TEN, 0L));
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void raiseSalaryRepeatableRead_success() {
        Employee emp = createEmployee(1L, "A", "B", createDepartment(1L), new BigDecimal("1000"));
        EmployeeResponse expected = mock(EmployeeResponse.class);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(employeeMapper.toResponse(emp)).thenReturn(expected);

        assertSame(expected, employeeService.raiseSalaryRepeatableRead(1L, new BigDecimal("300"), 0L));
        assertEquals(new BigDecimal("1300"), emp.getSalary());
    }

    // --- updateEmployee ---

    @Test
    void updateEmployee_employeeNotFound_throws() {
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.updateEmployee(1L, req));
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateEmployee_departmentNotFound_throws() {
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.departmentId()).thenReturn(2L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(new Employee()));
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.updateEmployee(1L, req));
        assertEquals(ErrorCode.DEPARTMENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateEmployee_duplicateDifferentName_throws() {
        Department dept = createDepartment(1L);
        Employee existing = createEmployee(1L, "Ali", "M", dept, BigDecimal.TEN);
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.name()).thenReturn("Vali");
        when(req.surname()).thenReturn("M");
        when(req.departmentId()).thenReturn(1L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Vali", "M", 1L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> employeeService.updateEmployee(1L, req));
        assertEquals(ErrorCode.EMPLOYEE_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void updateEmployee_duplicateDifferentSurname_throws() {
        Department dept = createDepartment(1L);
        Employee existing = createEmployee(1L, "Ali", "M", dept, BigDecimal.TEN);
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.name()).thenReturn("Ali");
        when(req.surname()).thenReturn("K");
        when(req.departmentId()).thenReturn(1L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "K", 1L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> employeeService.updateEmployee(1L, req));
        assertEquals(ErrorCode.EMPLOYEE_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void updateEmployee_duplicateDifferentDepartment_throws() {
        Department oldDept = createDepartment(1L);
        Department newDept = createDepartment(2L);
        Employee existing = createEmployee(1L, "Ali", "M", oldDept, BigDecimal.TEN);
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.name()).thenReturn("Ali");
        when(req.surname()).thenReturn("M");
        when(req.departmentId()).thenReturn(2L);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(newDept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "M", 2L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> employeeService.updateEmployee(1L, req));
        assertEquals(ErrorCode.EMPLOYEE_ALREADY_EXISTS, ex.getErrorCode());
    }

    @Test
    void updateEmployee_duplicateSameAllFields_success() {
        Department dept = createDepartment(1L);
        Employee existing = createEmployee(1L, "Ali", "M", dept, BigDecimal.TEN);
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.name()).thenReturn("Ali");
        when(req.surname()).thenReturn("M");
        when(req.departmentId()).thenReturn(1L);
        EmployeeResponse expected = mock(EmployeeResponse.class);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "M", 1L)).thenReturn(true);
        when(employeeMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, employeeService.updateEmployee(1L, req));
        verify(employeeMapper).updateEntity(req, existing);
    }

    @Test
    void updateEmployee_notExists_success() {
        Department dept = createDepartment(2L);
        Employee existing = createEmployee(1L, "Ali", "M", createDepartment(1L), BigDecimal.TEN);
        EmployeeRequest req = mock(EmployeeRequest.class);
        when(req.name()).thenReturn("Vali");
        when(req.surname()).thenReturn("K");
        when(req.departmentId()).thenReturn(2L);
        EmployeeResponse expected = mock(EmployeeResponse.class);

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(dept));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Vali", "K", 2L)).thenReturn(false);
        when(employeeMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, employeeService.updateEmployee(1L, req));
        assertSame(dept, existing.getDepartment());
    }

    // --- deleteEmployee ---

    @Test
    void deleteEmployee_notFound_throws() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> employeeService.deleteEmployee(1L));
        assertEquals(ErrorCode.EMPLOYEE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteEmployee_success() {
        Employee emp = new Employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));

        employeeService.deleteEmployee(1L);

        verify(employeeRepository).delete(emp);
    }

    // --- transfer ---

    @Test
    void transfer_success() {
        Employee emp = createEmployee(1L, "A", "B", createDepartment(1L), new BigDecimal("1000"));
        Department targetDept = createDepartment(2L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(departmentRepository.findById(2L)).thenReturn(Optional.of(targetDept));

        employeeService.transfer(1L, 2L, new BigDecimal("10"));

        assertSame(targetDept, emp.getDepartment());
        verify(salaryService).raise(emp, new BigDecimal("10"));
        verify(auditLogService).log("TRANSFER", "Employee", 1L, AuditStatus.SUCCESS, "Employee transferred successfully");
    }

    @Test
    void transfer_employeeNotFound_logsFailedAndRethrows() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> employeeService.transfer(1L, 2L, new BigDecimal("10")));

        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(1L), eq(AuditStatus.FAILED), any());
    }

    @Test
    void transfer_departmentNotFound_logsFailedAndRethrows() {
        Employee emp = createEmployee(1L, "A", "B", createDepartment(1L), new BigDecimal("1000"));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(emp));
        when(departmentRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> employeeService.transfer(1L, 2L, new BigDecimal("10")));

        verify(auditLogService).log(eq("TRANSFER"), eq("Employee"), eq(1L), eq(AuditStatus.FAILED), any());
    }
}