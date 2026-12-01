package com.devsu.hackerearth.backend.client.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientEventDto {
  public enum EventType {CREATED, UPDATE, DELETED}

  private EventType eventType;
  private Long clientId;
  private String name;
  private boolean isActive;
}
