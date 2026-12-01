package com.devsu.hackerearth.backend.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.devsu.hackerearth.backend.account.controller.AccountController;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.service.AccountService;

@SpringBootTest
public class sampleTest {

	private AccountService accountService = mock(AccountService.class);
	private AccountController accountController = new AccountController(accountService);

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private AccountService accountServiceBean;

	@Test
	void createAccountTest() {
		// Arrange
		AccountDto newAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
		AccountDto createdAccount = new AccountDto(1L, "number", "savings", 0.0, true, 1L);
		when(accountService.create(newAccount)).thenReturn(createdAccount);

		// Act
		ResponseEntity<AccountDto> response = accountController.create(newAccount);

		// Assert
		assertEquals(HttpStatus.CREATED, response.getStatusCode());
		assertEquals(createdAccount, response.getBody());
	}

	@Test
	void transactionFlowIntegrationTest() throws Exception{
		Long clientId = 900L;
		AccountDto account = accountServiceBean.create(new AccountDto(null, "IT-" + System.nanoTime(),
		 "savings", 100.00, true, clientId));
		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();

		// F2 unretiro de 30 deja saldo de 70
		mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON)
		.content("{\"accountId\":"+account.getId() + ",\"amount\":-30}"))
		.andExpect(status().isCreated())
		.andExpect(jsonPath("$.balance").value(70.0))
		.andExpect(jsonPath("$.type").value("RETIRO"));

		//F3: rechazar un retiro de 100
		mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON)
		.content("{\"accountId\":"+account.getId()+",\"amount\":-100}"))
		.andExpect(status().isBadRequest())
		.andExpect(jsonPath("$.message").value("Saldo no disponible"));

		// F4: el informe solo presenta los movmientos acptados
		mockMvc.perform(get("/api/transactions/clients/" + clientId + "/report")
		.param("dateTransactionStart", "2000-01-01")
		.param("dateTransactionEnd", "2100-12-31"))
		.andExpect(status().isOk())
		.andExpect(jsonPath("$.length()").value(1))
		.andExpect(jsonPath("$[0].balance").value(70.0));
	}
}

