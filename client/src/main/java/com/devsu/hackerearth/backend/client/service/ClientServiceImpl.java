package com.devsu.hackerearth.backend.client.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.client.event.ClientEventDto;
import com.devsu.hackerearth.backend.client.event.ClientEventDto.EventType;
import com.devsu.hackerearth.backend.client.exception.BusinessException;
import com.devsu.hackerearth.backend.client.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.client.mapper.ClientMapper;
import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;
import com.devsu.hackerearth.backend.client.model.dto.PartialClientDto;
import com.devsu.hackerearth.backend.client.repository.ClientRepository;

@Service
public class ClientServiceImpl implements ClientService {

	private static final String CLIENT = "Cliente";
	private final ClientRepository clientRepository;
	private ApplicationEventPublisher eventPublisher;

	public ClientServiceImpl(ClientRepository clientRepository) {
		this.clientRepository = clientRepository;
	}

	@Autowired
	public void setEventPublisher(ApplicationEventPublisher eventPublisher)
	{
		this.eventPublisher = eventPublisher;
	}

	@Override
	@Transactional(readOnly = true)
	public List<ClientDto> getAll() {
		// Get all clients
		return clientRepository.findAll().stream().map(ClientMapper::toDto).collect(Collectors.toList());
	}

	@Override
	@Transactional(readOnly = true)
	public ClientDto getById(Long id) {
		// Get clients by id
		return ClientMapper.toDto(findClient(id));
	}

	@Override
	@Transactional
	public ClientDto create(ClientDto clientDto) {
		// Create client
		validate(clientDto);
		if(clientRepository.existsByDni(clientDto.getDni().trim()))
		{
			throw new BusinessException("Ya existe un cliente con el DNI " + clientDto.getDni());
		}
		Client client = new Client();
		ClientMapper.copyToEntity(clientDto, client);
		Client saved = clientRepository.save(client);
		publish(EventType.CREATED, saved);
		return ClientMapper.toDto(saved);
	}

	@Override
	@Transactional
	public ClientDto update(ClientDto clientDto) {
		// Update client
		if(clientDto == null || clientDto.getId() == null)
		{
			throw new BusinessException("El id del cliente es obligatorio");
		}
		validate(clientDto);
		Client client = findClient(clientDto.getId());
		if(clientRepository.existsByDniAndIdNot(clientDto.getDni().trim(), client.getId()))
		{
			throw new BusinessException("Ya existe un cliente con el DNI " + clientDto.getDni());
		}
		ClientMapper.copyToEntity(clientDto, client);
		Client saved = clientRepository.save(client);
		publish(EventType.UPDATE, saved);
		return ClientMapper.toDto(saved);
	}

	@Override
	@Transactional
    public ClientDto partialUpdate(Long id, PartialClientDto partialClientDto) {
			// Partial update account
			if(partialClientDto == null)
			{
				throw new BusinessException("El cuerpo de la solicitud es obligatorio");
			}
			Client client = findClient(id);
			client.setActive(partialClientDto.isActive());
			Client saved = clientRepository.save(client);
			publish(EventType.UPDATE, saved);
			return ClientMapper.toDto(saved);
    }

	@Override
	@Transactional
	public void deleteById(Long id) {
		// Delete client
		Client client = findClient(id);
		clientRepository.delete(client);
		publish(EventType.DELETED, client);
	}

	private Client findClient(Long id)
	{
		return clientRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException(CLIENT, id));
	}

	private void publish(EventType type, Client client)
	{
		if(eventPublisher != null)
		{
			eventPublisher.publishEvent(new ClientEventDto(type, client.getId(), client.getName(), client.isActive()));
		}
	}
	private static void validate(ClientDto dto)
	{
		if(dto == null){ throw new BusinessException("El cuerpo de la solicitud es obligatorio");}
		if(isBlank(dto.getName())) { throw new BusinessException("El nombre es obligatorio"); }
		if(isBlank(dto.getDni())) { throw new BusinessException("El DNI es obligatorio"); }
		if(isBlank(dto.getPassword())) { throw new BusinessException("El password es obligatorio"); }
		if(dto.getAge() < 0) { throw new BusinessException("La edad debe ser mayor a cero"); }
	}

	private static boolean isBlank(String value)
	{
		return value == null || value.trim().isEmpty();
	}
}
