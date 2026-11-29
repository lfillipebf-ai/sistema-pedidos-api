package br.com.luisfillipe.pedidos.dto;

import br.com.luisfillipe.pedidos.model.OrderStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(
    Long id,
    Long customerId,
    String customerName,
    OrderStatus status,
    BigDecimal total,
    OffsetDateTime createdAt,
    List<OrderItemResponse> items
) {}
