package br.com.luisfillipe.pedidos.dto;
import br.com.luisfillipe.pedidos.model.PaymentMethod;import jakarta.validation.constraints.NotNull;
public record PaymentRequest(@NotNull PaymentMethod method){}
