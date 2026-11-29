package br.com.luisfillipe.pedidos.service;

import br.com.luisfillipe.pedidos.dto.*;
import br.com.luisfillipe.pedidos.exception.ConflictException;
import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;
import br.com.luisfillipe.pedidos.model.*;
import br.com.luisfillipe.pedidos.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, CustomerRepository customers, ProductRepository products) {
        this.orders = orders;
        this.customers = customers;
        this.products = products;
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        Customer customer = customers.findById(request.customerId())
            .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado: " + request.customerId()));
        OrderEntity order = new OrderEntity();
        order.setCustomer(customer);
        BigDecimal total = BigDecimal.ZERO;

        for (OrderLineRequest line : request.items()) {
            Product product = products.findByIdForUpdate(line.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado: " + line.productId()));
            if (product.getStock() < line.quantity()) {
                throw new ConflictException("Estoque insuficiente para o produto: " + product.getName());
            }
            product.setStock(product.getStock() - line.quantity());

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(line.quantity());
            item.setUnitPrice(product.getPrice());
            order.getItems().add(item);
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
        }

        order.setTotal(total);
        return toResponse(orders.save(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list() {
        return orders.findAllWithDetails().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return toResponse(orders.findWithDetailsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado: " + id)));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> byCustomer(Long customerId) {
        if (!customers.existsById(customerId)) {
            throw new ResourceNotFoundException("Cliente não encontrado: " + customerId);
        }
        return orders.findAllWithDetailsByCustomerId(customerId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus nextStatus) {
        OrderEntity order = orders.findWithDetailsById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado: " + id));
        OrderStatus current = order.getStatus();
        boolean allowed = switch (current) {
            case PENDING -> nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.CANCELLED;
            case CONFIRMED -> nextStatus == OrderStatus.SHIPPED || nextStatus == OrderStatus.CANCELLED;
            case SHIPPED -> nextStatus == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
        if (!allowed) {
            throw new ConflictException("Transição de status não permitida: " + current + " -> " + nextStatus);
        }
        if (nextStatus == OrderStatus.CANCELLED) {
            for (OrderItem item : order.getItems()) {
                Product product = products.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto do pedido não encontrado"));
                product.setStock(Math.addExact(product.getStock(), item.getQuantity()));
            }
        }
        order.setStatus(nextStatus);
        return toResponse(order);
    }

    private OrderResponse toResponse(OrderEntity order) {
        List<OrderItemResponse> items = order.getItems().stream().map(item -> {
            BigDecimal subtotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            return new OrderItemResponse(item.getProduct().getId(), item.getProduct().getName(),
                item.getQuantity(), item.getUnitPrice(), subtotal);
        }).toList();
        return new OrderResponse(order.getId(), order.getCustomer().getId(), order.getCustomer().getName(),
            order.getStatus(), order.getTotal(), order.getCreatedAt(), items);
    }
}
