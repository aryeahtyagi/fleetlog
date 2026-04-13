package com.anand.fleetlog.web;

import com.anand.fleetlog.service.UserAdminService;
import com.anand.fleetlog.web.dto.UserRowDto;
import com.anand.fleetlog.web.dto.UserUpsertRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserAdminController {

  private final UserAdminService userAdminService;

  public UserAdminController(UserAdminService userAdminService) {
    this.userAdminService = userAdminService;
  }

  @GetMapping
  public List<UserRowDto> list() {
    return userAdminService.listUsers();
  }

  @PostMapping
  public UserRowDto create(@Valid @RequestBody UserUpsertRequest req) {
    return userAdminService.createEmployee(req);
  }

  @PutMapping("/{id}")
  public UserRowDto update(@PathVariable long id, @Valid @RequestBody UserUpsertRequest req) {
    return userAdminService.updateEmployee(id, req);
  }

  @DeleteMapping("/{id}")
  public void delete(@PathVariable long id) {
    userAdminService.deleteEmployee(id);
  }
}
