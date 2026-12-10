package br.com.luisfillipe.pedidos.service;

import br.com.luisfillipe.pedidos.dto.OrderItemResponse;
import br.com.luisfillipe.pedidos.dto.OrderLineRequest;
import br.com.luisfillipe.pedidos.dto.OrderRequest;
import br.com.luisfillipe.pedidos.dto.OrderResponse;
import br.com.luisfillipe.pedidos.exception.ConflictException;
import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;
import br.com.luisfillipe.pedidos.model.Customer;
import br.com.luisfillipe.pedidos.model.OrderEntity;
import br.com.luisfillipe.pedidos.model.OrderItem;
import br.com.luisfillipe.pedidos.model.OrderStatus;
import br.com.luisfillipe.pedidos.model.Product;
import br.com.luisfillipe.pedidos.repository.CustomerRepository;
import br.com.luisfillipe.pedidos.repository.OrderRepository;
import br.com.luisfillipe.pedidos.repository.ProductRepository;
import br.com.luisfillipe.pedidos.repository.PaymentRepository;
import br.com.luisfillipe.pedidos.model.PaymentStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {
    private static final BigDecimal MAX_ORDER_TOTAL = new BigDecimal("9999999999.99");

    private final OrderRepository orders;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final PaymentRepository payments;

    public OrderService(
            OrderRepository orders,
            CustomerRepository customers,
            ProductRepository products,
            PaymentRepository payments
    ) {
        this.orders = orders;
        this.customers = customers;
        this.products = products;
        this.payments = payments;
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Cliente não encontrado: " + request.customerId()
                ));

        // Consolida linhas repetidas para manter um único item por produto no pedido.
        Map<Long, Integer> requestedQuantities = new LinkedHashMap<>();
        try {
            for (OrderLineRequest line : request.items()) {
                requestedQuantities.merge(line.productId(), line.quantity(), Math::addExact);
            }
        } catch (ArithmeticException exception) {
            throw new ConflictException("A quantidade total de um produto excede o limite suportado.");
        }

        // Bloqueia os produtos em ordem crescente para reduzir risco de deadlock.
        Map<Long, Product> lockedProducts = new HashMap<>();
        requestedQuantities.keySet().stream()
                .sorted()
                .forEach(productId -> {
                    Product product = products.findByIdForUpdate(productId)
                            .orElseThrow(() -> new ResourceNotFoundException(
                                    "Produto não encontrado: " + productId
                            ));
                    lockedProducts.put(productId, product);
                });

        OrderEntity order = new OrderEntity();
        order.setCustomer(customer);
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> requested : requestedQuantities.entrySet()) {
            Product product = lockedProducts.get(requested.getKey());
            int quantity = requested.getValue();
            if (product.getStock() < quantity) {
                throw new ConflictException(
                        "Estoque insuficiente para o produto: " + product.getName()
                );
            }

            product.setStock(product.getStock() - quantity);

            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(quantity);
            item.setUnitPrice(product.getPrice());
            order.getItems().add(item);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            if (total.compareTo(MAX_ORDER_TOTAL) > 0) {
                throw new ConflictException("O total do pedido excede o limite monetário suportado.");
            }
        }

        order.setTotal(total);
        return toResponse(orders.save(order));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> list(Pageable pageable) {
        return orders.findAll(pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long id) {
        return toResponse(orders.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado: " + id)));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> byCustomer(Long customerId, Pageable pageable) {
        if (!customers.existsById(customerId)) {
            throw new ResourceNotFoundException("Cliente não encontrado: " + customerId);
        }
        return orders.findAllByCustomerId(customerId, pageable).map(this::toResponse);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus nextStatus) {
        // A consulta bloqueia somente a linha do pedido. Os relacionamentos lazy
        // são carregados dentro da transação, sem outer joins na consulta FOR UPDATE.
        OrderEntity order = orders.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado: " + id));

        OrderStatus current = order.getStatus();
        boolean allowed = switch (current) {
            case PENDING -> nextStatus == OrderStatus.CONFIRMED || nextStatus == OrderStatus.CANCELLED;
            case CONFIRMED -> nextStatus == OrderStatus.SHIPPED || nextStatus == OrderStatus.CANCELLED;
            case SHIPPED -> nextStatus == OrderStatus.DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };

        if (!allowed) {
            throw new ConflictException(
                    "Transição de status não permitida: " + current + " -> " + nextStatus
            );
        }

        if (nextStatus == OrderStatus.CANCELLED) {
            payments.findFirstByOrderIdOrderByCreatedAtDesc(order.getId()).ifPresent(payment -> {
                if (payment.getStatus() == PaymentStatus.APPROVED) payment.setStatus(PaymentStatus.REFUNDED);
                else if (payment.getStatus() == PaymentStatus.PENDING) payment.setStatus(PaymentStatus.REJECTED);
            });
            List<OrderItem> items = order.getItems().stream()
                    .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                    .toList();

            for (OrderItem item : items) {
                Product product = products.findByIdForUpdate(item.getProduct().getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Produto do pedido não encontrado"
                        ));
                try {
                    product.setStock(Math.addExact(product.getStock(), item.getQuantity()));
                } catch (ArithmeticException exception) {
                    throw new ConflictException(
                            "A devolução do estoque excede o limite suportado para o produto."
                    );
                }
            }
        }

        order.setStatus(nextStatus);
        return toResponse(order);
    }

    private OrderResponse toResponse(OrderEntity order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> {
                    BigDecimal subtotal = item.getUnitPrice()
                            .multiply(BigDecimal.valueOf(item.getQuantity()));
                    return new OrderItemResponse(
                            item.getProduct().getId(),
                            item.getProduct().getName(),
                            item.getQuantity(),
                            item.getUnitPrice(),
                            subtotal
                    );
                })
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomer().getId(),
                order.getCustomer().getName(),
                order.getStatus(),
                order.getTotal(),
                order.getCreatedAt(),
                items
        );
    }
}
