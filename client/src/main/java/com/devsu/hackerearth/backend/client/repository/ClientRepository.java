package com.devsu.hackerearth.backend.client.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.client.model.Client;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

  // impedir que se repita un DNI
  boolean existsByDni(String dni);
  boolean existsByDniAndIdNot(String dni, Long id);
}
