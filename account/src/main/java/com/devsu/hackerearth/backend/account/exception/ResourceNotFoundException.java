package com.devsu.hackerearth.backend.account.exception;

public class ResourceNotFoundException extends RuntimeException{
  private static final long serialVersionUID = 1L;
  public ResourceNotFoundException(String resource, Long id)
  {
    super(resource + " con id " + id + " no encontrado");
  }
}
