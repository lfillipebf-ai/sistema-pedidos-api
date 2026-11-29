package br.com.luisfillipe.pedidos.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="orders")
public class OrderEntity {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="customer_id",nullable=false) private Customer customer;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private OrderStatus status=OrderStatus.PENDING;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal total=BigDecimal.ZERO;
    @Column(name="created_at",nullable=false,updatable=false) private OffsetDateTime createdAt;
    @OneToMany(mappedBy="order",cascade=CascadeType.ALL,orphanRemoval=true) private List<OrderItem> items=new ArrayList<>();
    @PrePersist void onCreate(){createdAt=OffsetDateTime.now();}
    public Long getId(){return id;} public Customer getCustomer(){return customer;} public OrderStatus getStatus(){return status;} public BigDecimal getTotal(){return total;} public OffsetDateTime getCreatedAt(){return createdAt;} public List<OrderItem> getItems(){return items;}
    public void setCustomer(Customer customer){this.customer=customer;} public void setStatus(OrderStatus status){this.status=status;} public void setTotal(BigDecimal total){this.total=total;}
}
