package vn.htmp.moldprofile.api.controller.admin;

import com.github.pagehelper.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import vn.htmp.moldprofile.api.controller.AbstractBaseController;
import vn.htmp.moldprofile.business.service.admin.UserService;
import vn.htmp.moldprofile.dto.admin.user.request.UserCreateRequest;
import vn.htmp.moldprofile.dto.admin.user.request.UserListRequest;
import vn.htmp.moldprofile.dto.admin.user.response.UserListResponse;
import vn.htmp.moldprofile.dto.admin.user.response.UserResponse;
import vn.htmp.moldprofile.entity.generator.User;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;

@Tag(name = "UserController", description = "User CRUD API")
@RestController
@AllArgsConstructor
public class UserController extends AbstractBaseController {

    private final UserService userService;

    @Operation(summary = "Create a user")
    @PostMapping(value = "${endpoint.admin.user.create}")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request, BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        User user = (User) bindingResultWithValidate(bindingResult, request, userService::createUser);
        return ResponseEntity.status(HttpStatus.OK).body(UserResponse.of(user));
    }

    @Operation(summary = "Get a user by id")
    @GetMapping(value = "${endpoint.admin.user.getById}")
    public ResponseEntity<UserResponse> getById(@PathVariable("userId") Long userId) {
        return ResponseEntity.status(HttpStatus.OK).body(UserResponse.of(userService.getUser(userId)));
    }

    @Operation(summary = "List users")
    @GetMapping(value = "${endpoint.admin.user.list}")
    @SuppressWarnings("unchecked")
    public ResponseEntity<UserListResponse> list(
            @Valid UserListRequest request,
            BindingResult bindingResult)
            throws BindException, InvocationTargetException, IllegalAccessException, InstantiationException {
        Page<User> page = (Page<User>) bindingResultWithValidate(bindingResult, request, userService::listUsers);
        return ResponseEntity.status(HttpStatus.OK).body(UserListResponse.of(page));
    }
}
