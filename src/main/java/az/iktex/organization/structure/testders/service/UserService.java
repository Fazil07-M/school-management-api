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

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PassportRepository passportRepository;
    private final UserMapper userMapper;
    private final PassportMapper passportMapper;

    // Yeni istifadəçi yaradır.
    @Transactional
    public UserResponse createUser(UserRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new AlreadyExistsException(ErrorCode.USER_EMAIL_EXISTS, request.email());
        }

        User user = userMapper.toEntity(request);

        User savedUser = userRepository.save(user);

        return userMapper.toResponse(savedUser);
    }

    // ID üzrə istifadəçini və pasportunu tapır.
    public UserResponse getUserById(Long id) {

        User user = userRepository.findByIdWithPassport(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, id));

        return userMapper.toResponse(user);
    }

    // Email üzrə istifadəçini tapır.
    public UserResponse getUserByEmail(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, email));

        return userMapper.toResponse(user);
    }

    // Bütün istifadəçiləri qaytarır.
    public List<UserResponse> getAllUsers() {

        return userMapper.toResponseList(userRepository.findAll());
    }

    // Gender üzrə istifadəçiləri filtrləyir.
    public List<UserResponse> getUsersByGender(Gender gender) {

        return userMapper.toResponseList(
                userRepository.findByGender(gender));
    }

    // Pasportu olmayan istifadəçiləri qaytarır.
    public List<UserResponse> getUsersWithoutPassport() {

        return userMapper.toResponseList(
                userRepository.findUsersWithoutPassport());
    }

    // İstifadəçi məlumatlarını yeniləyir.
    @Transactional
    public UserResponse updateUser(Long id, UserRequest request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, id));

        if (userRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new AlreadyExistsException(ErrorCode.USER_EMAIL_USED, request.email());
        }

        userMapper.updateEntity(request, user);

        return userMapper.toResponse(user);
    }

    // İstifadəçini silir.
    @Transactional
    public void deleteUser(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, id));

        userRepository.delete(user);
    }

    // İstifadəçiyə pasport əlavə edir.
    @Transactional
    public PassportResponse addPassport(
            Long userId, PassportRequest request) {

        User user = userRepository.findByIdWithPassport(userId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, userId));

        if (user.getPassport() != null) {
            throw new AlreadyExistsException(ErrorCode.USER_PASSPORT_EXISTS, userId);
        }

        if (passportRepository.existsBySerialNumber(request.serialNumber())) {
            throw new AlreadyExistsException(
                    ErrorCode.PASSPORT_SERIAL_EXISTS, request.serialNumber());
        }

        Passport passport = passportMapper.toEntity(request);

        user.setPassport(passport);

        userRepository.save(user);

        return passportMapper.toResponse(passport);
    }

    // İstifadəçinin pasportunu qaytarır.
    public PassportResponse getPassport(Long userId) {

        Passport passport = passportRepository
                .findByUserId(userId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.PASSPORT_NOT_FOUND, userId));

        return passportMapper.toResponse(passport);
    }

    // İstifadəçinin pasportunu silir.
    @Transactional
    public void deletePassport(Long userId) {

        User user = userRepository.findByIdWithPassport(userId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.USER_NOT_FOUND, userId));

        if (user.getPassport() == null) {
            throw new NotFoundException(ErrorCode.PASSPORT_NOT_FOUND, userId);
        }

        user.setPassport(null);
    }
}