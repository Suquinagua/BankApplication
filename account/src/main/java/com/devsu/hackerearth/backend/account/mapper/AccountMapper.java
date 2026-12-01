package com.devsu.hackerearth.backend.account.mapper;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;

public final class AccountMapper {
  private AccountMapper(){}

  public static AccountDto toDto(Account account)
  {
    return new AccountDto(account.getId(), account.getNumber(), account.getType()
    , account.getInitialAmount(), account.isActive(), account.getClientId());
  }

  public static void copyToEntity(AccountDto dto, Account account)
  {
    account.setNumber(dto.getNumber().trim());
    account.setType(dto.getType().trim());
    account.setInitialAmount(dto.getInitialAmount());
    account.setActive(dto.isActive());
    account.setClientId(dto.getClientId());
  }
}
