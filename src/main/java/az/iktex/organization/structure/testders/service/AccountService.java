package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.response.AccountResponse;
import az.iktex.organization.structure.testders.entity.Account;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.enums.RevokeReason;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final TokenBlacklistService blacklistService;

    @Transactional(readOnly = true)
    public List<AccountResponse> findAll(Role role) {
        List<Account> accounts = role == null
                ? accountRepository.findAll()
                : accountRepository.findAllByRole(role);
        return accounts.stream().map(AccountResponse::from).toList();
    }

    @Transactional
    public AccountResponse changeRole(Long id, Role newRole, Long currentAdminId) {
        if (id.equals(currentAdminId)) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        }
        Account account = getAccount(id);
        account.setRole(newRole);
        accountRepository.save(account);
        blacklistService.revokeAll(id, RevokeReason.ADMIN_REVOKE);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse disable(Long id, Long currentAdminId) {
        if (id.equals(currentAdminId)) {
            throw new AlreadyExistsException(ErrorCode.ACCOUNT_SELF_MODIFICATION);
        }
        Account account = getAccount(id);
        account.setEnabled(false);
        accountRepository.save(account);
        blacklistService.revokeAll(id, RevokeReason.ACCOUNT_DISABLED);
        return AccountResponse.from(account);
    }

    @Transactional
    public AccountResponse enable(Long id) {
        Account account = getAccount(id);
        account.setEnabled(true);
        return AccountResponse.from(accountRepository.save(account));
    }

    @Transactional
    public void revokeTokens(Long id) {
        getAccount(id);
        blacklistService.revokeAll(id, RevokeReason.ADMIN_REVOKE);
    }

    private Account getAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND));
    }
}