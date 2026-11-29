package br.com.luisfillipe.pedidos.dto;

import br.com.luisfillipe.pedidos.model.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(@NotNull OrderStatus status) {}
