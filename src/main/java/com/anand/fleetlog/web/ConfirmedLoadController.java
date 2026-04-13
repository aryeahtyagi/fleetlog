package com.anand.fleetlog.web;

import com.anand.fleetlog.service.ConfirmedLoadService;
import com.anand.fleetlog.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/confirmed-loads")
public class ConfirmedLoadController {

  private final ConfirmedLoadService loadService;

  public ConfirmedLoadController(ConfirmedLoadService loadService) {
    this.loadService = loadService;
  }

  @GetMapping
  public List<ConfirmedLoadDto> list() {
    return loadService.listAll();
  }

  @PostMapping
  public ConfirmedLoadDto create(@RequestBody LoadWriteRequest req) {
    return loadService.create(req);
  }

  @PutMapping("/{id}")
  public ConfirmedLoadDto update(@PathVariable long id, @RequestBody LoadWriteRequest req) {
    return loadService.update(id, req);
  }

  @DeleteMapping("/{id}")
  public void delete(@PathVariable long id) {
    loadService.delete(id);
  }

  @PostMapping("/{id}/flag")
  public ConfirmedLoadDto initFlag(@PathVariable long id, @RequestBody FlagInitRequest req) {
    return loadService.initFlag(id, req);
  }

  @DeleteMapping("/{id}/flag")
  public ConfirmedLoadDto removeFlag(@PathVariable long id) {
    return loadService.removeFlag(id);
  }

  @PatchMapping("/{id}/flag/type")
  public ConfirmedLoadDto updateFlagType(
      @PathVariable long id, @RequestBody FlagTypeUpdateRequest req) {
    return loadService.updateFlagType(id, req);
  }

  @PostMapping("/{id}/flag/comments")
  public ConfirmedLoadDto addComment(
      @PathVariable long id, @Valid @RequestBody CommentPostRequest req) {
    return loadService.addFlagComment(id, req);
  }
}
