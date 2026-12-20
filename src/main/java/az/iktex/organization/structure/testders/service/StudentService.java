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

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final StudentMapper studentMapper;
    private final EnrollmentService enrollmentService;

    // Yeni tələbə yaradır.
    @Transactional
    public StudentResponse createStudent(StudentRequest request) {

        Student student = studentMapper.toEntity(request);

        Student savedStudent = studentRepository.save(student);

        return studentMapper.toResponse(savedStudent);
    }

    // ID üzrə tələbəni kursları ilə birlikdə tapır.
    public StudentResponse getStudentById(Long id) {

        Student student = studentRepository.findByIdWithCourses(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, id));

        return studentMapper.toDetailResponse(student);
    }

    // Bütün tələbələri qaytarır.
    public List<StudentResponse> getAllStudents() {

        return studentMapper.toResponseList(studentRepository.findAll());
    }

    // Ad üzrə tələbələri tapır.
    public List<StudentResponse> getStudentsByName(String name) {

        return studentMapper.toResponseList(
                studentRepository.findByName(name));
    }

    // Heç bir kursa yazılmamış tələbələri qaytarır.
    public List<StudentResponse> getStudentsWithoutCourses() {

        return studentMapper.toResponseList(
                studentRepository.findByCoursesIsEmpty());
    }

    // Tələbəyə kurs əlavə edir.
    @Transactional
    public StudentResponse enrollStudent(Long studentId, Long courseId) {

        Student student = studentRepository.findByIdWithCourses(studentId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId));

        if (student.getCourses().contains(course)) {
            throw new AlreadyExistsException(ErrorCode.STUDENT_ALREADY_ENROLLED, studentId, courseId);
        }

        enrollmentService.reserveSeat(courseId);

        student.addCourse(course);

        return studentMapper.toDetailResponse(student);
    }

    // Tələbəni kursdan çıxarır.
    @Transactional
    public StudentResponse unenrollStudent(Long studentId, Long courseId) {

        Student student = studentRepository.findByIdWithCourses(studentId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId));

        if (!student.getCourses().contains(course)) {
            throw new NotFoundException(ErrorCode.STUDENT_NOT_ENROLLED, studentId, courseId);
        }

        student.removeCourse(course);

        return studentMapper.toDetailResponse(student);
    }

    // Tələbə məlumatlarını yeniləyir.
    @Transactional
    public StudentResponse updateStudent(Long id, StudentRequest request) {

        Student student = studentRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, id));

        studentMapper.updateEntity(request, student);

        return studentMapper.toResponse(student);
    }

    // Tələbənin kurs sayını qaytarır.
    public Integer countStudentCourses(Long studentId) {

        return studentRepository.countStudentCourses(studentId);
    }

    // Tələbəni silir.
    @Transactional
    public void deleteStudent(Long id) {

        Student student = studentRepository.findByIdWithCourses(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, id));

        student.getCourses().clear();

        studentRepository.delete(student);
    }

    // REPEATABLE_READ izolyasiyası ilə tələbəni kursa yazır.
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public StudentResponse enrollWithRepeatableRead(
            Long studentId,
            Long courseId,
            long delayMs) {

        Student student = studentRepository.findByIdWithCourses(studentId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId));

        if (student.getCourses().contains(course)) {
            throw new AlreadyExistsException(ErrorCode.STUDENT_ALREADY_ENROLLED, studentId, courseId);
        }

        Long enrolledCount =
                studentRepository.countStudentsByCourseId(courseId);

        if (enrolledCount >= course.getCapacity()) {
            throw new BusinessException(ErrorCode.COURSE_CAPACITY_FULL, courseId);
        }

        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }

        student.addCourse(course);

        return studentMapper.toDetailResponse(student);
    }

    // SERIALIZABLE izolyasiyası ilə tələbəni kursa yazır.
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public StudentResponse enrollWithSerializable(
            Long studentId,
            Long courseId,
            long delayMs) {

        Student student = studentRepository.findByIdWithCourses(studentId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId));

        Course course = courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId));

        if (student.getCourses().contains(course)) {
            throw new AlreadyExistsException(ErrorCode.STUDENT_ALREADY_ENROLLED, studentId, courseId);
        }

        Long enrolledCount =
                studentRepository.countStudentsByCourseId(courseId);

        if (enrolledCount >= course.getCapacity()) {
            throw new BusinessException(ErrorCode.COURSE_CAPACITY_FULL, courseId);
        }

        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }

        student.addCourse(course);

        return studentMapper.toDetailResponse(student);
    }
}