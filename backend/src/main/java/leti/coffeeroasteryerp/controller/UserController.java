package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.auth.LoginResponse;
import leti.coffeeroasteryerp.dto.user.ChangePasswordRequest;
import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UpdateUserRequest;
import leti.coffeeroasteryerp.dto.user.UpdateUserStatusRequest;
import leti.coffeeroasteryerp.dto.user.UserCredentialsResponse;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.exception.ConflictException;
import leti.coffeeroasteryerp.service.UserService;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/users")
public class UserController {
    private final UserService userService;
    private final AuthSessionResponse authSessionResponse;

    @Autowired
    public UserController(final UserService userService, final AuthSessionResponse authSessionResponse) {
        this.userService = userService;
        this.authSessionResponse = authSessionResponse;
    }

    @PostMapping
    public UserCredentialsResponse registerUsers(
            @Valid @RequestBody final NewUserRequest request
    ) {
        return userService.registerUsers(request);
    }

    @PostMapping("/{id}/password-reset")
    public UserCredentialsResponse resetPassword(
            @PathVariable("id") final Long userId,
            @AuthenticationPrincipal final Jwt jwt
    ) {
        if (userId.equals(Long.valueOf(jwt.getSubject()))) {
            throw new ConflictException("Свой пароль меняйте через меню «Сменить пароль»");
        }

        return userService.resetPassword(userId);
    }

    @PutMapping("/me/password")
    public ResponseEntity<LoginResponse> changePassword(@AuthenticationPrincipal final Jwt jwt,
                                                        @Valid @RequestBody final ChangePasswordRequest request)
            throws BadRequestException {
        return authSessionResponse.withRefreshCookie(
                userService.changePassword(Long.valueOf(jwt.getSubject()), request)
        );
    }

    @GetMapping
    public List<UserDto> getUsers() {
        return userService.getUsers();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateUser(
            @PathVariable("id") final Long userId,
            @Valid @RequestBody final UpdateUserRequest request
    ) {
        userService.updateUser(userId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable("id") final Long userId,
            @AuthenticationPrincipal final Jwt jwt
    ) {
        userService.deleteUser(userId, Long.valueOf(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateUserStatus(
            @PathVariable("id") final Long userId,
            @Valid @RequestBody final UpdateUserStatusRequest request
    ) {
        userService.updateUserStatus(userId, request.enabled());
        return ResponseEntity.noContent().build();
    }
}
