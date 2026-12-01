package com.devsu.hackerearth.backend.account.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.devsu.hackerearth.backend.account.model.dto.ClientEventDto;
import com.devsu.hackerearth.backend.account.service.ClientEventService;

@RestController
@RequestMapping("/api/internal/client-events")
public class ClientEventController {
  private final ClientEventService clientEventService;

  public ClientEventController(ClientEventService clientEventService)
  {
    this.clientEventService = clientEventService;
  }

  @PostMapping
  public ResponseEntity<Void> receive(@RequestBody ClientEventDto event)
  {
    clientEventService.handle(event);
    return ResponseEntity.accepted().build();
  }
}
