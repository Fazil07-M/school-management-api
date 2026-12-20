package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentRetryServiceTest {

    @Mock
    private StudentService studentService;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private EnrollmentRetryService enrollmentRetryService;

    private void stubTransactionManager() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
    }

    @Test
    void enrollWithRetry_successOnFirstAttempt() {
        stubTransactionManager();
        StudentResponse expected = mock(StudentResponse.class);
        when(studentService.enrollWithSerializable(1L, 2L, 0L)).thenReturn(expected);

        StudentResponse result = enrollmentRetryService.enrollWithRetry(1L, 2L, 0L);

        assertSame(expected, result);
        verify(studentService, times(1)).enrollWithSerializable(1L, 2L, 0L);
    }

    @Test
    void enrollWithRetry_failsTwiceThenSucceeds() {
        stubTransactionManager();
        StudentResponse expected = mock(StudentResponse.class);
        when(studentService.enrollWithSerializable(1L, 2L, 0L))
                .thenThrow(new PessimisticLockingFailureException("conflict 1"))
                .thenThrow(new PessimisticLockingFailureException("conflict 2"))
                .thenReturn(expected);

        StudentResponse result = enrollmentRetryService.enrollWithRetry(1L, 2L, 0L);

        assertSame(expected, result);
        verify(studentService, times(3)).enrollWithSerializable(1L, 2L, 0L);
    }

    @Test
    void enrollWithRetry_failsThreeTimes_rethrowsException() {
        stubTransactionManager();
        when(studentService.enrollWithSerializable(1L, 2L, 0L))
                .thenThrow(new PessimisticLockingFailureException("conflict 1"))
                .thenThrow(new PessimisticLockingFailureException("conflict 2"))
                .thenThrow(new PessimisticLockingFailureException("conflict 3"));

        PessimisticLockingFailureException ex = assertThrows(
                PessimisticLockingFailureException.class,
                () -> enrollmentRetryService.enrollWithRetry(1L, 2L, 0L));

        assertEquals("conflict 3", ex.getMessage());
        verify(studentService, times(3)).enrollWithSerializable(1L, 2L, 0L);
    }
}