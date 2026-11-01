package leti.coffeeroasteryerp.controller;

import jakarta.validation.Valid;
import leti.coffeeroasteryerp.dto.user.NewUserRequest;
import leti.coffeeroasteryerp.dto.user.UserDto;
import leti.coffeeroasteryerp.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/auth")
public class UserController {
    private final UserService userService;

    @Autowired
    public UserController(final UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public UserDto registerUsers(@Valid @RequestBody NewUserRequest request) {
        return userService.registerUsers(request);
    }
}
