package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.dto.OrderRequest;
import br.com.luisfillipe.pedidos.dto.OrderResponse;
import br.com.luisfillipe.pedidos.dto.OrderStatusRequest;
import br.com.luisfillipe.pedidos.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service){this.service=service;}

    @GetMapping
    public List<OrderResponse> list(){return service.list();}

    @GetMapping("/{id}")
    public OrderResponse get(@PathVariable Long id){return service.get(id);}

    @GetMapping("/customer/{customerId}")
    public List<OrderResponse> byCustomer(@PathVariable Long customerId){return service.byCustomer(customerId);}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody OrderRequest request){return service.create(request);}

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id,@Valid @RequestBody OrderStatusRequest request){return service.updateStatus(id,request.status());}
}
