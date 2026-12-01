package com.devsu.hackerearth.backend.client.mapper;

import com.devsu.hackerearth.backend.client.model.Client;
import com.devsu.hackerearth.backend.client.model.dto.ClientDto;

public final class ClientMapper {

  private ClientMapper(){}

  public static ClientDto toDto(Client client){
    return new ClientDto(client.getId(), client.getDni(), client.getName(), client.getPassword(),
    client.getGender(), client.getAge(), client.getAddress(), client.getPhone(), client.isActive());
  }

  public static void copyToEntity(ClientDto dto, Client client){
    client.setDni(dto.getDni().trim());
    client.setName(dto.getName().trim());
    client.setPassword(dto.getPassword());
    client.setGender(dto.getGender());
    client.setAge(dto.getAge());
    client.setAddress(dto.getAddress());
    client.setPhone(dto.getPhone());
    client.setActive(dto.isActive());
  }
}
