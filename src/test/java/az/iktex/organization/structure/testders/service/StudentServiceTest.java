package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.StudentRequest;
import az.iktex.organization.structure.testders.dto.response.StudentResponse;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StudentMapper studentMapper;

    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private StudentService studentService;

    private Student createStudent(Long id) {
        Student s = new Student();
        s.setId(id);
        s.setCourses(new HashSet<>());
        return s;
    }

    private Course createCourse(Long id, int capacity) {
        Course c = new Course();
        c.setId(id);
        c.setCapacity(capacity);
        c.setStudents(new HashSet<>());
        return c;
    }

    // --- createStudent ---

    @Test
    void createStudent_success() {
        StudentRequest req = mock(StudentRequest.class);
        Student entity = new Student();
        Student saved = new Student();
        StudentResponse expected = mock(StudentResponse.class);

        when(studentMapper.toEntity(req)).thenReturn(entity);
        when(studentRepository.save(entity)).thenReturn(saved);
        when(studentMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, studentService.createStudent(req));
    }

    // --- getStudentById ---

    @Test
    void getStudentById_success() {
        Student student = createStudent(1L);
        StudentResponse expected = mock(StudentResponse.class);
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(studentMapper.toDetailResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.getStudentById(1L));
    }

    @Test
    void getStudentById_notFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.getStudentById(1L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    // --- getAllStudents / getStudentsByName / getStudentsWithoutCourses ---

    @Test
    void getAllStudents_returnsMappedList() {
        List<Student> list = List.of(createStudent(1L));
        List<StudentResponse> expected = List.of(mock(StudentResponse.class));
        when(studentRepository.findAll()).thenReturn(list);
        when(studentMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, studentService.getAllStudents());
    }

    @Test
    void getStudentsByName_returnsMappedList() {
        List<Student> list = List.of(createStudent(1L));
        List<StudentResponse> expected = List.of(mock(StudentResponse.class));
        when(studentRepository.findByName("Ali")).thenReturn(list);
        when(studentMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, studentService.getStudentsByName("Ali"));
    }

    @Test
    void getStudentsWithoutCourses_returnsMappedList() {
        List<Student> list = List.of(createStudent(1L));
        List<StudentResponse> expected = List.of(mock(StudentResponse.class));
        when(studentRepository.findByCoursesIsEmpty()).thenReturn(list);
        when(studentMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, studentService.getStudentsWithoutCourses());
    }

    // --- enrollStudent ---

    @Test
    void enrollStudent_studentNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollStudent(1L, 2L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollStudent_courseNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(createStudent(1L)));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollStudent(1L, 2L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollStudent_alreadyEnrolled_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);
        student.getCourses().add(course);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> studentService.enrollStudent(1L, 2L));
        assertEquals(ErrorCode.STUDENT_ALREADY_ENROLLED, ex.getErrorCode());
        verifyNoInteractions(enrollmentService);
    }

    @Test
    void enrollStudent_success() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);
        StudentResponse expected = mock(StudentResponse.class);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentMapper.toDetailResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.enrollStudent(1L, 2L));
        verify(enrollmentService).reserveSeat(2L);
        assertTrue(student.getCourses().contains(course));
    }

    // --- unenrollStudent ---

    @Test
    void unenrollStudent_studentNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.unenrollStudent(1L, 2L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void unenrollStudent_courseNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(createStudent(1L)));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.unenrollStudent(1L, 2L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void unenrollStudent_notEnrolled_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.unenrollStudent(1L, 2L));
        assertEquals(ErrorCode.STUDENT_NOT_ENROLLED, ex.getErrorCode());
    }

    @Test
    void unenrollStudent_success() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);
        student.getCourses().add(course);
        StudentResponse expected = mock(StudentResponse.class);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentMapper.toDetailResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.unenrollStudent(1L, 2L));
        assertFalse(student.getCourses().contains(course));
    }

    // --- updateStudent ---

    @Test
    void updateStudent_notFound_throws() {
        StudentRequest req = mock(StudentRequest.class);
        when(studentRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.updateStudent(1L, req));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateStudent_success() {
        StudentRequest req = mock(StudentRequest.class);
        Student student = createStudent(1L);
        StudentResponse expected = mock(StudentResponse.class);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(studentMapper.toResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.updateStudent(1L, req));
        verify(studentMapper).updateEntity(req, student);
    }

    // --- countStudentCourses ---

    @Test
    void countStudentCourses_returnsCount() {
        when(studentRepository.countStudentCourses(1L)).thenReturn(3);
        assertEquals(3, studentService.countStudentCourses(1L));
    }

    // --- deleteStudent ---

    @Test
    void deleteStudent_notFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.deleteStudent(1L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteStudent_success() {
        Student student = createStudent(1L);
        student.getCourses().add(createCourse(2L, 10));
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));

        studentService.deleteStudent(1L);

        assertTrue(student.getCourses().isEmpty());
        verify(studentRepository).delete(student);
    }

    // --- enrollWithRepeatableRead ---

    @Test
    void enrollWithRepeatableRead_studentNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollWithRepeatableRead(1L, 2L, 0L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollWithRepeatableRead_courseNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(createStudent(1L)));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollWithRepeatableRead(1L, 2L, 0L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollWithRepeatableRead_alreadyEnrolled_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);
        student.getCourses().add(course);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> studentService.enrollWithRepeatableRead(1L, 2L, 0L));
        assertEquals(ErrorCode.STUDENT_ALREADY_ENROLLED, ex.getErrorCode());
    }

    @Test
    void enrollWithRepeatableRead_capacityFull_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(5L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> studentService.enrollWithRepeatableRead(1L, 2L, 0L));
        assertEquals(ErrorCode.COURSE_CAPACITY_FULL, ex.getErrorCode());
    }

    @Test
    void enrollWithRepeatableRead_interrupted_throwsIllegalState() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(2L);

        Thread.currentThread().interrupt();
        try {
            assertThrows(IllegalStateException.class,
                    () -> studentService.enrollWithRepeatableRead(1L, 2L, 50L));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void enrollWithRepeatableRead_success() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);
        StudentResponse expected = mock(StudentResponse.class);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(2L);
        when(studentMapper.toDetailResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.enrollWithRepeatableRead(1L, 2L, 0L));
        assertTrue(student.getCourses().contains(course));
    }

    // --- enrollWithSerializable ---

    @Test
    void enrollWithSerializable_studentNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollWithSerializable(1L, 2L, 0L));
        assertEquals(ErrorCode.STUDENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollWithSerializable_courseNotFound_throws() {
        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(createStudent(1L)));
        when(courseRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> studentService.enrollWithSerializable(1L, 2L, 0L));
        assertEquals(ErrorCode.COURSE_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enrollWithSerializable_alreadyEnrolled_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 10);
        student.getCourses().add(course);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> studentService.enrollWithSerializable(1L, 2L, 0L));
        assertEquals(ErrorCode.STUDENT_ALREADY_ENROLLED, ex.getErrorCode());
    }

    @Test
    void enrollWithSerializable_capacityFull_throws() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(5L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> studentService.enrollWithSerializable(1L, 2L, 0L));
        assertEquals(ErrorCode.COURSE_CAPACITY_FULL, ex.getErrorCode());
    }

    @Test
    void enrollWithSerializable_interrupted_throwsIllegalState() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(2L);

        Thread.currentThread().interrupt();
        try {
            assertThrows(IllegalStateException.class,
                    () -> studentService.enrollWithSerializable(1L, 2L, 50L));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void enrollWithSerializable_success() {
        Student student = createStudent(1L);
        Course course = createCourse(2L, 5);
        StudentResponse expected = mock(StudentResponse.class);

        when(studentRepository.findByIdWithCourses(1L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(2L)).thenReturn(Optional.of(course));
        when(studentRepository.countStudentsByCourseId(2L)).thenReturn(2L);
        when(studentMapper.toDetailResponse(student)).thenReturn(expected);

        assertSame(expected, studentService.enrollWithSerializable(1L, 2L, 0L));
        assertTrue(student.getCourses().contains(course));
    }
}