package br.com.luisfillipe.pedidos.service;
import br.com.luisfillipe.pedidos.model.PaymentMethod;import org.springframework.context.annotation.Profile;import org.springframework.stereotype.Component;import java.util.UUID;
@Component public class SandboxPaymentGateway implements PaymentGateway {
 public String createPayment(Long paymentId,Long orderId,java.math.BigDecimal amount,PaymentMethod method){return "sandbox_"+UUID.randomUUID();}
}
