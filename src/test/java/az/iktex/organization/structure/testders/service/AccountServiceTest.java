package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.response.AccountResponse;
import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TokenBlacklistService blacklistService;

    @InjectMocks
    private AccountService accountService;

    private Account createAccount(Long id, Role role, boolean enabled) {
        return Account.builder()
                .id(id)
                .username("user" + id)
                .email("user" + id + "@test.az")
                .password("encoded")
                .role(role)
                .enabled(enabled)
                .createdAt(Instant.now())
                .build();
    }

    // --- findAll ---

    @Test
    void findAll_withoutRole_returnsAllAccounts() {
        Account a1 = createAccount(1L, Role.ADMIN, true);
        Account a2 = createAccount(2L, Role.USER, true);
        when(accountRepository.findAll()).thenReturn(List.of(a1, a2));

        List<AccountResponse> result = accountService.findAll(null);

        assertEquals(2, result.size());
        verify(accountRepository).findAll();
        verify(accountRepository, never()).findAllByRole(any());
    }

    @Test
    void findAll_withRole_returnsFilteredAccounts() {
        Account a1 = createAccount(2L, Role.MANAGER, true);
        when(accountRepository.findAllByRole(Role.MANAGER)).thenReturn(List.of(a1));

        List<AccountResponse> result = accountService.findAll(Role.MANAGER);

        assertEquals(1, result.size());
        assertEquals(Role.MANAGER, result.get(0).role());
        verify(accountRepository).findAllByRole(Role.MANAGER);
        verify(accountRepository, never()).findAll();
    }

    // --- changeRole ---

    @Test
    void changeRole_selfModification_throws() {
        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> accountService.changeRole(1L, Role.USER, 1L));
        assertEquals(ErrorCode.ACCOUNT_SELF_MODIFICATION, ex.getErrorCode());
        verifyNoInteractions(accountRepository, blacklistService);
    }

    @Test
    void changeRole_notFound_throws() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> accountService.changeRole(2L, Role.MANAGER, 1L));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void changeRole_success() {
        Account account = createAccount(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));

        AccountResponse res = accountService.changeRole(2L, Role.MANAGER, 1L);

        assertEquals(Role.MANAGER, account.getRole());
        assertEquals(Role.MANAGER, res.role());
        verify(accountRepository).save(account);
        verify(blacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }

    // --- disable ---

    @Test
    void disable_selfModification_throws() {
        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> accountService.disable(1L, 1L));
        assertEquals(ErrorCode.ACCOUNT_SELF_MODIFICATION, ex.getErrorCode());
        verifyNoInteractions(accountRepository, blacklistService);
    }

    @Test
    void disable_notFound_throws() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> accountService.disable(2L, 1L));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void disable_success() {
        Account account = createAccount(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));

        AccountResponse res = accountService.disable(2L, 1L);

        assertFalse(account.isEnabled());
        assertFalse(res.enabled());
        verify(accountRepository).save(account);
        verify(blacklistService).revokeAll(2L, RevokeReason.ACCOUNT_DISABLED);
    }

    // --- enable ---

    @Test
    void enable_notFound_throws() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> accountService.enable(2L));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void enable_success() {
        Account account = createAccount(2L, Role.USER, false);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));
        when(accountRepository.save(account)).thenReturn(account);

        AccountResponse res = accountService.enable(2L);

        assertTrue(account.isEnabled());
        assertTrue(res.enabled());
        verify(accountRepository).save(account);
    }

    // --- revokeTokens ---

    @Test
    void revokeTokens_notFound_throws() {
        when(accountRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> accountService.revokeTokens(2L));
        assertEquals(ErrorCode.ACCOUNT_NOT_FOUND, ex.getErrorCode());
        verifyNoInteractions(blacklistService);
    }

    @Test
    void revokeTokens_success() {
        Account account = createAccount(2L, Role.USER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(account));

        accountService.revokeTokens(2L);

        verify(blacklistService).revokeAll(2L, RevokeReason.ADMIN_REVOKE);
    }
}