package com.devsu.hackerearth.backend.client.event;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class ClientEventPublisher {

  private static final Logger log = LoggerFactory.getLogger(ClientEventPublisher.class);
  private static final int MAX_ATTEMPTS = 3;

  private final RestTemplate restTemplate;
  private final String eventsUrl;

  public ClientEventPublisher(RestTemplateBuilder builder, @Value("${account.service.url:http://localhost:8000}") String accountServiceUrl)
  {
    this.restTemplate = builder.setConnectTimeout(Duration.ofSeconds(2)).setReadTimeout(Duration.ofSeconds(3)).build();
    this.eventsUrl = accountServiceUrl + "/api/internal/client-events";
  }

  @Async
  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
  public void publish(ClientEventDto event)
  {
    for(int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++)
    {
      try
      {
        restTemplate.postForEntity(eventsUrl, event, Void.class);
        log.info("Evento {} para el cliente {} entregado", event.getEventType(), event.getClientId());
        return;
      }
      catch(RestClientException ex)
      {
        log.warn("El {}/{} intento de entregar el evento al cliente {} fallo {}", attempt, MAX_ATTEMPTS, event.getClientId(), ex.getMessage());
        if(!pause(attempt))
        {
          return;
        }
      }
    }
    log.error("El Evento {} para el cliente {} no pudo ser entregado", event.getEventType(), event.getClientId());
  }

  private static boolean pause(int attempt)
    {
      try{
        Thread.sleep(500L * attempt);
        return true;
      }
      catch(InterruptedException e){
        Thread.currentThread().interrupt();
        return false;
      }
    }
}
