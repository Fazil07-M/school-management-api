package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    @Test
    void reserveSeat_courseNotFound_throws() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> enrollmentService.reserveSeat(1L));

        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
        verifyNoInteractions(studentRepository);
    }

    @Test
    void reserveSeat_capacityFull_throws() {
        Course course = new Course();
        course.setCapacity(10);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(1L)).thenReturn(10L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> enrollmentService.reserveSeat(1L));

        assertEquals(ErrorCode.COURSE_CAPACITY_FULL, ex.getErrorCode());
    }

    @Test
    void reserveSeat_hasAvailableSeat_success() {
        Course course = new Course();
        course.setCapacity(10);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(1L)).thenReturn(9L);

        assertDoesNotThrow(() -> enrollmentService.reserveSeat(1L));
    }
}