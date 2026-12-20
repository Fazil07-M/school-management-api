package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.CourseRequest;
import az.iktex.organization.structure.testders.dto.response.CourseResponse;
import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.CourseMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private CourseMapper courseMapper;

    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private CourseService courseService;

    private Course createCourse(Long id, String title) {
        Course c = new Course();
        c.setId(id);
        c.setTitle(title);
        c.setStudents(new HashSet<>());
        return c;
    }

    // --- createCourse ---

    @Test
    void createCourse_alreadyExists_throws() {
        CourseRequest req = mock(CourseRequest.class);
        when(req.title()).thenReturn("Java Basics");
        when(courseRepository.existsByTitle("Java Basics")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> courseService.createCourse(req));
        assertEquals(ErrorCode.COURSE_ALREADY_EXISTS, ex.getErrorCode());
        verify(courseRepository, never()).save(any());
    }

    @Test
    void createCourse_success() {
        CourseRequest req = mock(CourseRequest.class);
        when(req.title()).thenReturn("Java Basics");
        Course entity = new Course();
        Course saved = new Course();
        CourseResponse expected = mock(CourseResponse.class);

        when(courseRepository.existsByTitle("Java Basics")).thenReturn(false);
        when(courseMapper.toEntity(req)).thenReturn(entity);
        when(courseRepository.save(entity)).thenReturn(saved);
        when(courseMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, courseService.createCourse(req));
    }

    // --- getCourseById ---

    @Test
    void getCourseById_notFound_throws() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> courseService.getCourseById(1L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getCourseById_success() {
        Course course = createCourse(1L, "Java");
        CourseResponse expected = mock(CourseResponse.class);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseMapper.toResponse(course)).thenReturn(expected);

        assertSame(expected, courseService.getCourseById(1L));
    }

    // --- getAllCourses ---

    @Test
    void getAllCourses_returnsMappedList() {
        List<Course> list = List.of(createCourse(1L, "Java"));
        List<CourseResponse> expected = List.of(mock(CourseResponse.class));
        when(courseRepository.findAll()).thenReturn(list);
        when(courseMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, courseService.getAllCourses());
    }

    // --- getStudentsByCourse ---

    @Test
    void getStudentsByCourse_notFound_throws() {
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> courseService.getStudentsByCourse(1L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getStudentsByCourse_success() {
        Student student = new Student();
        Course course = createCourse(1L, "Java");
        course.setStudents(Set.of(student));
        List<StudentResponse> expected = List.of(mock(StudentResponse.class));

        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));
        when(studentMapper.toResponseList(List.of(student))).thenReturn(expected);

        assertSame(expected, courseService.getStudentsByCourse(1L));
    }

    // --- countStudentsByCourse ---

    @Test
    void countStudentsByCourse_notFound_throws() {
        when(courseRepository.existsById(1L)).thenReturn(false);

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> courseService.countStudentsByCourse(1L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
        verify(courseRepository, never()).countStudentsByCourseId(any());
    }

    @Test
    void countStudentsByCourse_success() {
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(courseRepository.countStudentsByCourseId(1L)).thenReturn(5);

        assertEquals(5, courseService.countStudentsByCourse(1L));
    }

    // --- updateCourse ---

    @Test
    void updateCourse_notFound_throws() {
        CourseRequest req = mock(CourseRequest.class);
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> courseService.updateCourse(1L, req));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateCourse_titleUsedByAnother_throws() {
        Course existing = createCourse(1L, "Old Title");
        CourseRequest req = mock(CourseRequest.class);
        when(req.title()).thenReturn("Taken Title");

        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(courseRepository.existsByTitle("Taken Title")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> courseService.updateCourse(1L, req));
        assertEquals(ErrorCode.COURSE_TITLE_USED, ex.getErrorCode());
        verify(courseMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateCourse_sameTitle_success() {
        Course existing = createCourse(1L, "Same Title");
        CourseRequest req = mock(CourseRequest.class);
        when(req.title()).thenReturn("Same Title");
        CourseResponse expected = mock(CourseResponse.class);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(courseRepository.existsByTitle("Same Title")).thenReturn(true);
        when(courseMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, courseService.updateCourse(1L, req));
        verify(courseMapper).updateEntity(req, existing);
    }

    @Test
    void updateCourse_newUniqueTitle_success() {
        Course existing = createCourse(1L, "Old Title");
        CourseRequest req = mock(CourseRequest.class);
        when(req.title()).thenReturn("New Title");
        CourseResponse expected = mock(CourseResponse.class);

        when(courseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(courseRepository.existsByTitle("New Title")).thenReturn(false);
        when(courseMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, courseService.updateCourse(1L, req));
        verify(courseMapper).updateEntity(req, existing);
    }

    // --- deleteCourse ---

    @Test
    void deleteCourse_notFound_throws() {
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> courseService.deleteCourse(1L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteCourse_withStudents_removesCourseFromStudentsAndDeletes() {
        Course course = createCourse(1L, "Java");
        Student student = mock(Student.class);
        course.setStudents(Set.of(student));

        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));

        courseService.deleteCourse(1L);

        verify(student).removeCourse(course);
        verify(courseRepository).delete(course);
    }
}