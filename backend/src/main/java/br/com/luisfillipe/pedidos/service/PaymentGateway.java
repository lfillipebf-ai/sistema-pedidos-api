package br.com.luisfillipe.pedidos.service;
import br.com.luisfillipe.pedidos.model.PaymentMethod;
public interface PaymentGateway { String createPayment(Long paymentId,Long orderId,java.math.BigDecimal amount,PaymentMethod method); }
