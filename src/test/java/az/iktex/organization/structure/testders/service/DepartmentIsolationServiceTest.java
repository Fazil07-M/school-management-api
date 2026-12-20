package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentIsolationServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DepartmentIsolationService departmentIsolationService;

    @Test
    void readCommittedReport_returnsReportMap() {
        BigDecimal first = new BigDecimal("1000.00");
        BigDecimal second = new BigDecimal("1200.00");
        when(departmentRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(first, second);

        Map<String, Object> result = departmentIsolationService.readCommittedReport(1L, 0L);

        assertEquals(first, result.get("firstAvg"));
        assertEquals(second, result.get("secondAvg"));
        assertEquals("READ_COMMITTED", result.get("isolation"));
        verify(departmentRepository, times(2)).findAverageSalaryByDepartmentId(1L);
    }

    @Test
    void repeatableReadReport_returnsReportMap() {
        BigDecimal avg = new BigDecimal("1000.00");
        when(departmentRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(avg, avg);

        Map<String, Object> result = departmentIsolationService.repeatableReadReport(1L, 0L);

        assertEquals(avg, result.get("firstAvg"));
        assertEquals(avg, result.get("secondAvg"));
        assertEquals("REPEATABLE_READ", result.get("isolation"));
        verify(departmentRepository, times(2)).findAverageSalaryByDepartmentId(1L);
    }

    @Test
    void readCommittedReport_whenInterrupted_throwsIllegalStateException() {
        when(departmentRepository.findAverageSalaryByDepartmentId(1L))
                .thenReturn(new BigDecimal("1000.00"));

        Thread.currentThread().interrupt();
        try {
            assertThrows(IllegalStateException.class,
                    () -> departmentIsolationService.readCommittedReport(1L, 50L));
        } finally {
            Thread.interrupted(); // clear interrupt flag
        }
    }
}