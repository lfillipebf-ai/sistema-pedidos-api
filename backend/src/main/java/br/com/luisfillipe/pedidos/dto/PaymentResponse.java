package br.com.luisfillipe.pedidos.dto;
import br.com.luisfillipe.pedidos.model.*;import java.math.BigDecimal;import java.time.OffsetDateTime;
public record PaymentResponse(Long id,Long orderId,PaymentStatus status,PaymentMethod method,BigDecimal amount,String providerReference,OffsetDateTime createdAt,OffsetDateTime updatedAt){}
