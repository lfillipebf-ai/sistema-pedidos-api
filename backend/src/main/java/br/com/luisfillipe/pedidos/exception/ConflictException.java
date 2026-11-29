package br.com.luisfillipe.pedidos.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
