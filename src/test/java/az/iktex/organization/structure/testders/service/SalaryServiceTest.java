package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class SalaryServiceTest {

    private final SalaryService salaryService = new SalaryService();

    @Test
    void raise_withinLimit_updatesSalary() {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("1000.00"));

        salaryService.raise(employee, new BigDecimal("15"));

        assertEquals(new BigDecimal("1150.00"), employee.getSalary());
    }

    @Test
    void raise_exactLimit_updatesSalary() {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("8000.00"));

        salaryService.raise(employee, new BigDecimal("25"));

        assertEquals(new BigDecimal("10000.00"), employee.getSalary());
    }

    @Test
    void raise_exceedsLimit_throwsBusinessExceptionAndDoesNotUpdate() {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("9500.00"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> salaryService.raise(employee, new BigDecimal("10")));

        assertEquals(ErrorCode.EMPLOYEE_SALARY_RANGE, ex.getErrorCode());
        assertEquals(new BigDecimal("9500.00"), employee.getSalary());
    }
}