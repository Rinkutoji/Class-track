package com.classtrack.controller;

import com.classtrack.dto.request.AccountStatusRequest;
import com.classtrack.dto.request.ResetPasswordRequest;
import com.classtrack.security.CurrentUser;
import com.classtrack.service.AccountService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Accounts")
@RestController
@RequestMapping("/api/v1/users/{id}")
public class UserAccountController {

    private final AccountService accounts;

    public UserAccountController(AccountService accounts) {
        this.accounts = accounts;
    }

    @PatchMapping("/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setStatus(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                          @Valid @RequestBody AccountStatusRequest request) {
        accounts.setStatus(user, id, request.status());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id,
                              @Valid @RequestBody ResetPasswordRequest request) {
        accounts.resetPassword(user, id, request.password());
    }
}
