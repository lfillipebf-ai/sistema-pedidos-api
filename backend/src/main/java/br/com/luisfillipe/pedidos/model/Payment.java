package br.com.luisfillipe.pedidos.model;
import jakarta.persistence.*;import java.math.BigDecimal;import java.time.OffsetDateTime;
@Entity @Table(name="payments",uniqueConstraints={@UniqueConstraint(name="uk_payments_order",columnNames="order_id"),@UniqueConstraint(name="uk_payments_idempotency",columnNames="idempotency_key")})
public class Payment {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) private OrderEntity order;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) private PaymentStatus status=PaymentStatus.PENDING;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=8) private PaymentMethod method;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
 @Column(name="idempotency_key",nullable=false,length=100) private String idempotencyKey;
 @Column(name="provider_reference",length=100) private String providerReference;
 @Column(name="created_at",nullable=false,updatable=false) private OffsetDateTime createdAt;
 @Column(name="updated_at",nullable=false) private OffsetDateTime updatedAt;
 @PrePersist void create(){createdAt=OffsetDateTime.now();updatedAt=createdAt;} @PreUpdate void update(){updatedAt=OffsetDateTime.now();}
 protected Payment(){}
 public Payment(OrderEntity order,PaymentMethod method,String key,String reference){this.order=order;this.method=method;this.amount=order.getTotal();this.idempotencyKey=key;this.providerReference=reference;}
 public Long getId(){return id;}public OrderEntity getOrder(){return order;}public PaymentStatus getStatus(){return status;}public PaymentMethod getMethod(){return method;}public BigDecimal getAmount(){return amount;}public String getIdempotencyKey(){return idempotencyKey;}public String getProviderReference(){return providerReference;}public OffsetDateTime getCreatedAt(){return createdAt;}public OffsetDateTime getUpdatedAt(){return updatedAt;}public void setStatus(PaymentStatus s){status=s;} public void setProviderReference(String reference){providerReference=reference;}
}
