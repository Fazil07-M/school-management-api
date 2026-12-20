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

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    private final AuditLogService auditLogService;
    private final SalaryService salaryService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;

    // Yeni işçi yaradır.
    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, request.departmentId()));

        if (employeeRepository.existsByNameAndSurnameAndDepartmentId(
                request.name(), request.surname(), request.departmentId())) {

            throw new AlreadyExistsException(
                    ErrorCode.EMPLOYEE_ALREADY_EXISTS, request.name(), request.surname());
        }

        Employee employee = employeeMapper.toEntity(request);
        employee.setDepartment(department);

        Employee savedEmployee = employeeRepository.save(employee);

        return employeeMapper.toResponse(savedEmployee);
    }

    // ID üzrə işçini tapır.
    public EmployeeResponse getEmployeeById(Long id) {

        Employee employee = employeeRepository.findByIdWithDepartment(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));

        return employeeMapper.toResponse(employee);
    }

    // Bütün işçiləri qaytarır.
    public List<EmployeeResponse> getAllEmployees() {

        return employeeMapper.toResponseList(
                employeeRepository.findAll());
    }

    // Müəyyən şöbənin işçilərini qaytarır.
    public List<EmployeeResponse> getEmployeesByDepartment(Long departmentId) {

        if (!departmentRepository.existsById(departmentId)) {
            throw new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, departmentId);
        }

        return employeeMapper.toResponseList(
                employeeRepository.findByDepartmentId(departmentId));
    }

    // Maaş aralığına görə işçiləri tapır.
    public List<EmployeeResponse> getEmployeesBySalaryRange(
            BigDecimal minSalary, BigDecimal maxSalary) {

        if (minSalary == null || maxSalary == null) {
            throw new InvalidRequestException(ErrorCode.EMPLOYEE_SALARY_RANGE);
        }

        if (minSalary.compareTo(maxSalary) > 0) {
            throw new InvalidRequestException(ErrorCode.EMPLOYEE_SALARY_RANGE);
        }

        return employeeMapper.toResponseList(
                employeeRepository.findBySalaryBetween(minSalary, maxSalary));
    }

    // Bütün işçilərin orta maaşını hesablayır.
    public BigDecimal getAverageSalary() {

        Double average = employeeRepository.findAverageSalary();

        return average == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(average);
    }

    // READ_COMMITTED səviyyəsində maaşı artırır.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse raiseSalaryReadCommitted(
            Long id, BigDecimal amount, long delayMs) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));
        System.out.println(
                "THREAD: " + Thread.currentThread().getName()
                + " | READ SALARY: " + employee.getSalary()
        );

        sleep(delayMs);
        System.out.println(
                "THREAD: " + Thread.currentThread().getName()
                + " | NEW SALARY: " + employee.getSalary().add(amount)
        );
        employee.setSalary(employee.getSalary().add(amount));

        return employeeMapper.toResponse(employee);
    }

    // REPEATABLE_READ səviyyəsində maaşı artırır.
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public EmployeeResponse raiseSalaryRepeatableRead(
            Long id, BigDecimal amount, long delayMs) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));

        sleep(delayMs);

        employee.setSalary(employee.getSalary().add(amount));

        return employeeMapper.toResponse(employee);
    }

    // İşçi məlumatlarını yeniləyir.
    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, request.departmentId()));

        if (employeeRepository.existsByNameAndSurnameAndDepartmentId(
                request.name(), request.surname(), request.departmentId())
                && (!employee.getName().equals(request.name())
                || !employee.getSurname().equals(request.surname())
                || !employee.getDepartment().getId().equals(request.departmentId()))) {

            throw new AlreadyExistsException(
                    ErrorCode.EMPLOYEE_ALREADY_EXISTS, request.name(), request.surname());
        }

        employeeMapper.updateEntity(request, employee);
        employee.setDepartment(department);

        return employeeMapper.toResponse(employee);
    }

    // ID üzrə işçini silir.
    @Transactional
    public void deleteEmployee(Long id) {

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));

        employeeRepository.delete(employee);
    }

    // İşçini başqa şöbəyə keçirir və maaşını artırır.
    @Transactional
    public void transfer(
            Long employeeId,
            Long departmentId,
            BigDecimal raisePercent) {

        try {
            Employee employee = employeeRepository.findById(employeeId)
                    .orElseThrow(() ->
                            new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, employeeId));

            Department department = departmentRepository.findById(departmentId)
                    .orElseThrow(() ->
                            new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, departmentId));

            employee.setDepartment(department);

            salaryService.raise(employee, raisePercent);

            // Uğurlu əməliyyatı audit cədvəlinə yazırıq.
            auditLogService.log(
                    "TRANSFER",
                    "Employee",
                    employeeId,
                    AuditStatus.SUCCESS,
                    "Employee transferred successfully"
            );

        } catch (RuntimeException e) {

            // Xəta baş verdikdə FAILED audit qeydi yaradırıq.
            auditLogService.log(
                    "TRANSFER",
                    "Employee",
                    employeeId,
                    AuditStatus.FAILED,
                    e.getMessage()
            );

            throw e;
        }
    }

    // Verilmiş müddət ərzində cari axını gözlədir.
    private void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}