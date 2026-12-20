package az.iktex.organization.structure.testders.controller;

import az.iktex.organization.structure.testders.dto.request.ChangeRoleRequest;
import az.iktex.organization.structure.testders.dto.response.AccountResponse;
import az.iktex.organization.structure.testders.enums.Role;
import az.iktex.organization.structure.testders.security.AuthPrincipal;
import az.iktex.organization.structure.testders.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AccountService accountService;

    @GetMapping
    public List<AccountResponse> list(@RequestParam(required = false) Role role) {
        return accountService.findAll(role);
    }

    @PatchMapping("/{id}/role")
    public AccountResponse changeRole(@PathVariable Long id,
                                      @Valid @RequestBody ChangeRoleRequest request,
                                      @AuthenticationPrincipal AuthPrincipal principal) {
        return accountService.changeRole(id, request.role(), principal.accountId());
    }

    @PatchMapping("/{id}/disable")
    public AccountResponse disable(@PathVariable Long id,
                                   @AuthenticationPrincipal AuthPrincipal principal) {
        return accountService.disable(id, principal.accountId());
    }

    @PatchMapping("/{id}/enable")
    public AccountResponse enable(@PathVariable Long id) {
        return accountService.enable(id);
    }

    @PostMapping("/{id}/revoke-tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeTokens(@PathVariable Long id) {
        accountService.revokeTokens(id);
    }
}