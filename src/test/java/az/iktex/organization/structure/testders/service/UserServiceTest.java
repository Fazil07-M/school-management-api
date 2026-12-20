package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.PassportRequest;
import az.iktex.organization.structure.testders.dto.request.UserRequest;
import az.iktex.organization.structure.testders.dto.response.PassportResponse;
import az.iktex.organization.structure.testders.dto.response.UserResponse;
import az.iktex.organization.structure.testders.entity.Gender;
import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.PassportRepository;
import az.iktex.organization.structure.testders.repository.UserRepository;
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
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PassportRepository passportRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PassportMapper passportMapper;

    @InjectMocks
    private UserService userService;

    // --- createUser ---

    @Test
    void createUser_emailExists_throws() {
        UserRequest req = mock(UserRequest.class);
        when(req.email()).thenReturn("fazil@test.az");
        when(userRepository.existsByEmail("fazil@test.az")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> userService.createUser(req));
        assertEquals(ErrorCode.USER_EMAIL_EXISTS, ex.getErrorCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_success() {
        UserRequest req = mock(UserRequest.class);
        when(req.email()).thenReturn("fazil@test.az");
        User entity = new User();
        User saved = new User();
        UserResponse expected = mock(UserResponse.class);

        when(userRepository.existsByEmail("fazil@test.az")).thenReturn(false);
        when(userMapper.toEntity(req)).thenReturn(entity);
        when(userRepository.save(entity)).thenReturn(saved);
        when(userMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, userService.createUser(req));
    }

    // --- getUserById ---

    @Test
    void getUserById_notFound_throws() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.getUserById(1L));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getUserById_success() {
        User user = new User();
        UserResponse expected = mock(UserResponse.class);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertSame(expected, userService.getUserById(1L));
    }

    // --- getUserByEmail ---

    @Test
    void getUserByEmail_notFound_throws() {
        when(userRepository.findByEmail("x@test.az")).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.getUserByEmail("x@test.az"));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getUserByEmail_success() {
        User user = new User();
        UserResponse expected = mock(UserResponse.class);
        when(userRepository.findByEmail("fazil@test.az")).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertSame(expected, userService.getUserByEmail("fazil@test.az"));
    }

    // --- getAllUsers / getUsersByGender / getUsersWithoutPassport ---

    @Test
    void getAllUsers_returnsMappedList() {
        List<User> list = List.of(new User());
        List<UserResponse> expected = List.of(mock(UserResponse.class));
        when(userRepository.findAll()).thenReturn(list);
        when(userMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, userService.getAllUsers());
    }

    @Test
    void getUsersByGender_returnsMappedList() {
        List<User> list = List.of(new User());
        List<UserResponse> expected = List.of(mock(UserResponse.class));
        when(userRepository.findByGender(Gender.MALE)).thenReturn(list);
        when(userMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, userService.getUsersByGender(Gender.MALE));
    }

    @Test
    void getUsersWithoutPassport_returnsMappedList() {
        List<User> list = List.of(new User());
        List<UserResponse> expected = List.of(mock(UserResponse.class));
        when(userRepository.findUsersWithoutPassport()).thenReturn(list);
        when(userMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, userService.getUsersWithoutPassport());
    }

    // --- updateUser ---

    @Test
    void updateUser_notFound_throws() {
        UserRequest req = mock(UserRequest.class);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.updateUser(1L, req));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateUser_emailUsedByAnother_throws() {
        User user = new User();
        UserRequest req = mock(UserRequest.class);
        when(req.email()).thenReturn("taken@test.az");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("taken@test.az", 1L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> userService.updateUser(1L, req));
        assertEquals(ErrorCode.USER_EMAIL_USED, ex.getErrorCode());
        verify(userMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateUser_success() {
        User user = new User();
        UserRequest req = mock(UserRequest.class);
        when(req.email()).thenReturn("new@test.az");
        UserResponse expected = mock(UserResponse.class);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("new@test.az", 1L)).thenReturn(false);
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertSame(expected, userService.updateUser(1L, req));
        verify(userMapper).updateEntity(req, user);
    }

    // --- deleteUser ---

    @Test
    void deleteUser_notFound_throws() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.deleteUser(1L));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteUser_success() {
        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteUser(1L);

        verify(userRepository).delete(user);
    }

    // --- addPassport ---

    @Test
    void addPassport_userNotFound_throws() {
        PassportRequest req = mock(PassportRequest.class);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.addPassport(1L, req));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void addPassport_alreadyHasPassport_throws() {
        User user = new User();
        user.setPassport(new Passport());
        PassportRequest req = mock(PassportRequest.class);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> userService.addPassport(1L, req));
        assertEquals(ErrorCode.USER_PASSPORT_EXISTS, ex.getErrorCode());
    }

    @Test
    void addPassport_serialExists_throws() {
        User user = new User();
        PassportRequest req = mock(PassportRequest.class);
        when(req.serialNumber()).thenReturn("AZE12345");
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(passportRepository.existsBySerialNumber("AZE12345")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> userService.addPassport(1L, req));
        assertEquals(ErrorCode.PASSPORT_SERIAL_EXISTS, ex.getErrorCode());
    }

    @Test
    void addPassport_success() {
        User user = new User();
        PassportRequest req = mock(PassportRequest.class);
        when(req.serialNumber()).thenReturn("AZE12345");
        Passport passport = new Passport();
        PassportResponse expected = mock(PassportResponse.class);

        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));
        when(passportRepository.existsBySerialNumber("AZE12345")).thenReturn(false);
        when(passportMapper.toEntity(req)).thenReturn(passport);
        when(passportMapper.toResponse(passport)).thenReturn(expected);

        assertSame(expected, userService.addPassport(1L, req));
        assertSame(passport, user.getPassport());
        verify(userRepository).save(user);
    }

    // --- getPassport ---

    @Test
    void getPassport_notFound_throws() {
        when(passportRepository.findByUserId(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.getPassport(1L));
        assertEquals(ErrorCode.PASSPORT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getPassport_success() {
        Passport passport = new Passport();
        PassportResponse expected = mock(PassportResponse.class);
        when(passportRepository.findByUserId(1L)).thenReturn(Optional.of(passport));
        when(passportMapper.toResponse(passport)).thenReturn(expected);

        assertSame(expected, userService.getPassport(1L));
    }

    // --- deletePassport ---

    @Test
    void deletePassport_userNotFound_throws() {
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.deletePassport(1L));
        assertEquals(ErrorCode.USER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deletePassport_passportNotFound_throws() {
        User user = new User();
        user.setPassport(null);
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> userService.deletePassport(1L));
        assertEquals(ErrorCode.PASSPORT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deletePassport_success() {
        User user = new User();
        user.setPassport(new Passport());
        when(userRepository.findByIdWithPassport(1L)).thenReturn(Optional.of(user));

        userService.deletePassport(1L);

        assertNull(user.getPassport());
    }
}