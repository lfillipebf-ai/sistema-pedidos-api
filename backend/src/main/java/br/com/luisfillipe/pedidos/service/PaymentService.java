package br.com.luisfillipe.pedidos.service;
import br.com.luisfillipe.pedidos.dto.*;import br.com.luisfillipe.pedidos.exception.*;import br.com.luisfillipe.pedidos.model.*;import br.com.luisfillipe.pedidos.repository.*;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
@Service public class PaymentService {
 private final PaymentRepository payments;private final OrderRepository orders;private final PaymentGateway gateway;
 public PaymentService(PaymentRepository p,OrderRepository o,PaymentGateway g){payments=p;orders=o;gateway=g;}
 @Transactional public PaymentResponse create(Long orderId,String key,PaymentRequest request){
  if(key==null||key.isBlank()||key.length()>100)throw new ConflictException("Informe uma chave Idempotency-Key válida (1 a 100 caracteres).");
  var existing=payments.findByIdempotencyKey(key);if(existing.isPresent()){Payment p=existing.get();if(!p.getOrder().getId().equals(orderId))throw new ConflictException("A chave de idempotência já foi utilizada em outro pedido.");return response(p);}
  OrderEntity order=orders.findByIdForUpdate(orderId).orElseThrow(()->new ResourceNotFoundException("Pedido não encontrado: "+orderId));
  if(order.getStatus()!=OrderStatus.PENDING)throw new ConflictException("Somente pedidos pendentes podem iniciar um pagamento.");
  var latest=payments.findFirstByOrderIdOrderByCreatedAtDesc(orderId);if(latest.isPresent()&&(latest.get().getStatus()==PaymentStatus.PENDING||latest.get().getStatus()==PaymentStatus.APPROVED))throw new ConflictException("Este pedido já possui um pagamento ativo ou aprovado.");
  Payment p=payments.saveAndFlush(new Payment(order,request.method(),key,"pending"));
  p.setProviderReference(gateway.createPayment(p.getId(),orderId,p.getAmount(),request.method()));
  return response(payments.save(p));
 }
 @Transactional public PaymentResponse sandboxDecision(Long id,boolean approve){
  Payment snapshot=payments.findById(id).orElseThrow(()->new ResourceNotFoundException("Pagamento não encontrado: "+id));
  OrderEntity order=orders.findByIdForUpdate(snapshot.getOrder().getId()).orElseThrow(()->new ResourceNotFoundException("Pedido não encontrado."));
  Payment p=payments.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Pagamento não encontrado: "+id));
  if(p.getStatus()!=PaymentStatus.PENDING)throw new ConflictException("Somente pagamentos pendentes podem receber uma decisão.");
  if(approve){p.setStatus(PaymentStatus.APPROVED);if(order.getStatus()!=OrderStatus.PENDING)throw new ConflictException("O pedido não está mais pendente.");order.setStatus(OrderStatus.CONFIRMED);}
  else p.setStatus(PaymentStatus.REJECTED);
  return response(p);
 }
 @Transactional(readOnly=true) public PaymentResponse get(Long id){return response(payments.findById(id).orElseThrow(()->new ResourceNotFoundException("Pagamento não encontrado: "+id)));}
 private PaymentResponse response(Payment p){return new PaymentResponse(p.getId(),p.getOrder().getId(),p.getStatus(),p.getMethod(),p.getAmount(),p.getProviderReference(),p.getCreatedAt(),p.getUpdatedAt());}
}
