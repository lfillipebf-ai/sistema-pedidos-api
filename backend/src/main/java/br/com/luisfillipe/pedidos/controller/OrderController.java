package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.model.*;
import br.com.luisfillipe.pedidos.repository.*;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;
    public OrderController(OrderRepository orders,CustomerRepository customers,ProductRepository products){this.orders=orders;this.customers=customers;this.products=products;}

    public record ItemRequest(@NotNull @Positive Long productId,@NotNull @Positive Integer quantity){}
    public record CreateRequest(@NotNull @Positive Long customerId,@NotEmpty @Size(max=50) List<@Valid ItemRequest> items){}
    public record StatusRequest(@NotNull OrderStatus status){}
    public record ItemView(Long productId,String productName,Integer quantity,BigDecimal unitPrice,BigDecimal subtotal){}
    public record OrderView(Long id,Long customerId,String customerName,OrderStatus status,BigDecimal total,OffsetDateTime createdAt,List<ItemView> items){}

    @GetMapping @Transactional
    public List<OrderView> list(){return orders.findAllWithDetails().stream().map(this::view).toList();}
    @GetMapping("/{id}") @Transactional
    public OrderView get(@PathVariable Long id){return view(findOrder(id));}
    @GetMapping("/customer/{customerId}") @Transactional
    public List<OrderView> byCustomer(@PathVariable @Positive Long customerId){
        if(!customers.existsById(customerId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Cliente não encontrado: "+customerId);
        return orders.findAllWithDetailsByCustomerId(customerId).stream().map(this::view).toList();
    }

    @PostMapping @ResponseStatus(HttpStatus.CREATED) @Transactional
    public OrderView create(@Valid @RequestBody CreateRequest request){
        Customer customer=customers.findById(request.customerId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cliente não encontrado: "+request.customerId()));
        OrderEntity order=new OrderEntity(); order.setCustomer(customer); BigDecimal total=BigDecimal.ZERO;
        for(ItemRequest line:request.items()){
            Product product=products.findByIdForUpdate(line.productId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto não encontrado: "+line.productId()));
            if(product.getStock()<line.quantity()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Estoque insuficiente para "+product.getName());
            product.setStock(product.getStock()-line.quantity());
            OrderItem item=new OrderItem(); item.setOrder(order); item.setProduct(product); item.setQuantity(line.quantity()); item.setUnitPrice(product.getPrice()); order.getItems().add(item);
            total=total.add(product.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }
        order.setTotal(total); return view(orders.save(order));
    }

    @PatchMapping("/{id}/status") @Transactional
    public OrderView status(@PathVariable Long id,@Valid @RequestBody StatusRequest request){
        OrderEntity order=findOrder(id); OrderStatus current=order.getStatus(),next=request.status();
        boolean allowed=switch(current){
            case PENDING -> next==OrderStatus.CONFIRMED||next==OrderStatus.CANCELLED;
            case CONFIRMED -> next==OrderStatus.SHIPPED||next==OrderStatus.CANCELLED;
            case SHIPPED -> next==OrderStatus.DELIVERED;
            case DELIVERED,CANCELLED -> false;
        };
        if(!allowed) throw new ResponseStatusException(HttpStatus.CONFLICT,"Transição de status não permitida: "+current+" -> "+next);
        if(next==OrderStatus.CANCELLED) for(OrderItem item:order.getItems()){
            Product product=products.findByIdForUpdate(item.getProduct().getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto do pedido não encontrado"));
            product.setStock(Math.addExact(product.getStock(),item.getQuantity()));
        }
        order.setStatus(next); return view(order);
    }
    private OrderEntity findOrder(Long id){return orders.findWithDetailsById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Pedido não encontrado: "+id));}
    private OrderView view(OrderEntity order){
        List<ItemView> items=order.getItems().stream().map(i->new ItemView(i.getProduct().getId(),i.getProduct().getName(),i.getQuantity(),i.getUnitPrice(),i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList();
        return new OrderView(order.getId(),order.getCustomer().getId(),order.getCustomer().getName(),order.getStatus(),order.getTotal(),order.getCreatedAt(),items);
    }
}
