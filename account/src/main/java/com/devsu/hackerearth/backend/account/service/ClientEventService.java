package com.devsu.hackerearth.backend.account.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.BusinessException;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.ClientSnapshot;
import com.devsu.hackerearth.backend.account.model.dto.ClientEventDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.ClientSnapshotRepository;

@Service
public class ClientEventService {
  private static final Logger log = LoggerFactory.getLogger(ClientEventService.class);
  private final ClientSnapshotRepository clientSnapshotRepository;
  private final AccountRepository accountRepository;

  public ClientEventService(ClientSnapshotRepository clientSnapshotRepository, AccountRepository accountRepository)
  {
    this.clientSnapshotRepository = clientSnapshotRepository;
    this.accountRepository = accountRepository;
  }

  @Transactional
  public void handle(ClientEventDto event)
  {
    if(event == null || event.getClientId() == null || event.getEventType() == null)
    {
      throw new BusinessException("El evento debe indicar el tipo y el id del cliente");
    }
    log.info("Client event received: {} for client {}", event.getEventType(), event.getClientId());

    boolean active = event.getEventType() != ClientEventDto.EventType.DELETED && event.isActive();
    clientSnapshotRepository.save(new ClientSnapshot(event.getClientId(), event.getName(), active));

    if(!active)
    {
      List<Account> accounts = accountRepository.findByClientId(event.getClientId());
      accounts.forEach(account -> account.setActive(false));
      accountRepository.saveAll(accounts);
    }
  }
}
