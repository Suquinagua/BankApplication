package com.devsu.hackerearth.backend.account.service;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.BusinessException;
import com.devsu.hackerearth.backend.account.exception.InsufficientBalanceException;
import com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.account.mapper.TransactionMapper;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.ClientSnapshot;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.ClientSnapshotRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

@Service
public class TransactionServiceImpl implements TransactionService {

	public static final String DEPOSIT = "DEPOSITO";
    public static final String WITHDRAWAL = "RETIRO";
    private static final String TRANSACTION = "Movimiento";
    private static final String ACCOUNT = "Cuenta";
    private final TransactionRepository transactionRepository;
    private AccountRepository accountRepository;
    private ClientSnapshotRepository clientSnapshotRepository;

	public TransactionServiceImpl(TransactionRepository transactionRepository) {
		this.transactionRepository = transactionRepository;
	}

    @Autowired
    public void setAccountRepository(AccountRepository accountRepository)
    {
        this.accountRepository = accountRepository;
    }

    @Autowired
    public void setClientSnapshotRepository(ClientSnapshotRepository clientSnapshotRepository)
    {
        this.clientSnapshotRepository = clientSnapshotRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionDto> getAll() {
        // Get all transactions
		return transactionRepository.findAll().stream().map(TransactionMapper::toDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionDto getById(Long id) {
        // Get transactions by id
		return TransactionMapper.toDto(findTransaction(id));
    }

    @Override
    @Transactional
    public TransactionDto create(TransactionDto transactionDto) {
        // Create transaction
		validate(transactionDto);
        Account account = lookActiveAccount(transactionDto.getAccountId());
        double newBalance = currentBalance(account) + transactionDto.getAmount();
        if (newBalance < 0) {
            throw new InsufficientBalanceException();
        }
        Transaction transaction = new Transaction();
        transaction.setAccountId(account.getId());
        transaction.setDate(transactionDto.getDate() != null ? transactionDto.getDate() : new Date());
        transaction.setAmount(transactionDto.getAmount());
        transaction.setType(typeFor(transactionDto.getAmount()));
        transaction.setBalance(newBalance);
        return TransactionMapper.toDto(transactionRepository.save(transaction));
    }

    @Override
    @Transactional
    public TransactionDto update(Long id, TransactionDto transactionDto)
    {
        validate(transactionDto);
        Transaction transaction = findTransaction(id);
        if(!transaction.getAccountId().equals(transactionDto.getAccountId())){
            throw new BusinessException("No se puede cambiar la cuenta de un movimiento");
        }
        lookActiveAccount(transaction.getAccountId());
        ensureIsLatest(transaction);
        double balanceBefore = transaction.getBalance() - transaction.getAmount();
        double newBalance = balanceBefore + transactionDto.getAmount();
        if(newBalance < 0)
        { throw new InsufficientBalanceException(); }
        if(transactionDto.getDate() != null)
        { transaction.setDate(transactionDto.getDate()); }

        transaction.setAmount(transactionDto.getAmount());
        transaction.setType(typeFor(transactionDto.getAmount()));
        transaction.setBalance(newBalance);
        return TransactionMapper.toDto(transactionRepository.save(transaction));
    }

    @Override
    @Transactional
    public void deleteById(Long id)
    {
        Transaction transaction = findTransaction(id);
        lookAccount(transaction.getAccountId());
        ensureIsLatest(transaction);
        transactionRepository.delete(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BankStatementDto> getAllByAccountClientIdAndDateBetween(Long clientId, Date dateTransactionStart,
            Date dateTransactionEnd) {
        if(clientId == null || dateTransactionStart == null ||dateTransactionEnd == null)
        {
            throw new BusinessException("El cliente y rango de fechas son obligatorios");
        }
        if(dateTransactionStart.after(dateTransactionEnd))
        {
            throw new BusinessException("La fecha inicial no puede ser mayor a la fecha final");
        }
        Map<Long, Account> accounts = accountRepository.findByClientId(clientId).stream().collect(Collectors.toMap(Account::getId, Function.identity()));
        if(accounts.isEmpty()){ return new ArrayList<>(); }

        String clientName = clientSnapshotRepository.findById(clientId).map(ClientSnapshot::getName).orElse("Cliente" + clientId);
		return transactionRepository.findByAccountIdInAndDateGreaterThanEqualAndDateLessThanOrderByDateAscIdAsc(accounts.keySet(),
        dateTransactionStart, endOfDayExclusive(dateTransactionEnd)).stream().map(t -> toStatementRow(t, accounts.get(t.getAccountId()), clientName)).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public TransactionDto getLastByAccountId(Long accountId) {
		return transactionRepository.findTopByAccountIdOrderByIdDesc(accountId).map(TransactionMapper::toDto).orElse(null);
    }

    private double currentBalance(Account account)
    {
        return transactionRepository.findTopByAccountIdOrderByIdDesc(account.getId()).map(Transaction::getBalance).orElse(account.getInitialAmount());
    }

    private Account lookAccount(Long accountId)
    {
        return accountRepository.findByForUpdate(accountId).orElseThrow(() -> new ResourceNotFoundException(ACCOUNT, accountId));
    }

    private Account lookActiveAccount(Long accountId)
    {
        Account account = lookAccount(accountId);
        if(!account.isActive()){
            throw new BusinessException("La cuenta " + account.getNumber()+ "esta inactiva");
        }
        return account;
    }

    private void ensureIsLatest(Transaction transaction)
    {
        Long latestId = transactionRepository.findTopByAccountIdOrderByIdDesc(transaction.getAccountId()).map(Transaction::getId).orElse(null);
        if(!transaction.getId().equals(latestId))
        {
            throw new BusinessException("Solo se puede modificar o eliminar el ultimo movimiento dse la cuenta");
        }
    }

    private Transaction findTransaction(Long id)
    {
        return transactionRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(TRANSACTION, id));
    }

    private static void validate(TransactionDto dto)
    {
        if(dto == null)
        {
            throw new BusinessException("El cuerpo de la solicitud es obligatorio");
        }
        if(dto.getAccountId() == null)
        {
            throw new BusinessException("La cuenta del movimiento es obligatoria");
        }
        if(dto.getAmount() == 0)
        {
            throw new BusinessException("El valor del movimeinto no puede ser cero");
        }
    }
    private static String typeFor(double amount)
    {
        return amount >0 ? DEPOSIT : WITHDRAWAL;
    }

    private static Date endOfDayExclusive(Date end)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(end);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        return calendar.getTime();
    }

    private static BankStatementDto toStatementRow(Transaction transaction, Account account, String clientName)
    {
        return new BankStatementDto(transaction.getDate(), clientName, account.getNumber(), account.getType(), account.getInitialAmount(), account.isActive(), transaction.getType(), transaction.getAmount(), transaction.getBalance());
    }

}
