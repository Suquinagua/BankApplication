package com.devsu.hackerearth.backend.account.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.BusinessException;
import com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.account.mapper.AccountMapper;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

@Service
public class AccountServiceImpl implements AccountService {

	private static final String ACCOUNT = "Cuenta";
    private final AccountRepository accountRepository;
    private TransactionRepository transactionRepository;

	public AccountServiceImpl(AccountRepository accountRepository) {
		this.accountRepository = accountRepository;
	}

    @Autowired
    public void setTransactionRepository(TransactionRepository transactionRepository)
    {
        this.transactionRepository = transactionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountDto> getAll() {
        // Get all accounts
		return accountRepository.findAll().stream().map(AccountMapper::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AccountDto getById(Long id) {
        // Get accounts by id
		return AccountMapper.toDto(findAccount(id));
    }

    @Override
    @Transactional
    public AccountDto create(AccountDto accountDto) {
        // Create account
		validate(accountDto);
        if(accountRepository.existsByNumber(accountDto.getNumber().trim()))
        {
            throw new BusinessException("Ya existe una cuenta con el numero " + accountDto.getNumber());
        }
        Account account = new Account();
        AccountMapper.copyToEntity(accountDto, account);
        return AccountMapper.toDto(accountRepository.save(account));
    }

    @Override
    @Transactional
    public AccountDto update(AccountDto accountDto) {
        // Update account
		if(accountDto == null || accountDto.getId() == null)
        {
            throw new BusinessException("El id de la cuenta es obligatorio");
        }
        validate(accountDto);
        Account account = findAccount(accountDto.getId());
        if(accountRepository.existsByNumberAndIdNot(accountDto.getNumber().trim(), account.getId()))
        {
            throw new BusinessException("Ya existe una cuenta con el numero " + accountDto.getNumber());
        }
        boolean amountChanged = Double.compare(account.getInitialAmount(), accountDto.getInitialAmount()) != 0;
        if(amountChanged && hasMovements(account.getId()))
        {
            throw new BusinessException("No se puede cambiar el monto inicial de una cuenta con movimientos");
        }
        AccountMapper.copyToEntity(accountDto, account);
        return AccountMapper.toDto(accountRepository.save(account));
    }

    @Override
    @Transactional
    public AccountDto partialUpdate(Long id, PartialAccountDto partialAccountDto) {
        // Partial update account
		if(partialAccountDto == null)
        {
            throw new BusinessException("El cuerpo de la solicitud es obligatorio");
        }
        Account account = findAccount(id);
        account.setActive(partialAccountDto.isActive());
        return AccountMapper.toDto(accountRepository.save(account));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Account account = findAccount(id);
        if(hasMovements(id))
        {
            throw new BusinessException("La cuenta tiene movimientos; desactivela con PATCH en lugar de eliminarla");
        }
        accountRepository.delete(account);
    }

    private Account findAccount(Long id)
    {
        return accountRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(ACCOUNT, id));
    }

    private boolean hasMovements(Long accountId)
    {
        return transactionRepository != null && transactionRepository.existsByAccountId(accountId);
    }

    private void validate(AccountDto dto)
    {
        if(dto == null)
        {
            throw new BusinessException("El cuerpo de la solicitud es obligatoria.");
        }
        if(isBlank(dto.getNumber()))
        {
            throw new BusinessException("El numero de cuenta es obligatorio");
        }
        if(isBlank(dto.getType()))
        {
            throw new BusinessException("El tipo de cuenta es obligatorio");
        }
        if(dto.getClientId() == null)
        {
            throw new BusinessException("El cliente de la cuenta es obligatorio");
        }
        if(dto.getInitialAmount() < 0)
        {
            throw new BusinessException("El monto inicial no puede ser negativo");
        }
    }

    private static boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
