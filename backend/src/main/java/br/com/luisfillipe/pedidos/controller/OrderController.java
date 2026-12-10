package br.com.luisfillipe.pedidos.controller;
import br.com.luisfillipe.pedidos.dto.*;import br.com.luisfillipe.pedidos.service.OrderService;import jakarta.validation.Valid;import org.springframework.data.domain.*;import org.springframework.data.web.PageableDefault;import org.springframework.http.HttpStatus;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/orders") public class OrderController {
 private final OrderService service;public OrderController(OrderService s){service=s;}
 @GetMapping public Page<OrderResponse> list(@PageableDefault(size=20,sort="id",direction=Sort.Direction.DESC) Pageable pageable){return service.list(pageable);}
 @GetMapping("/{id}") public OrderResponse get(@PathVariable Long id){return service.get(id);}
 @GetMapping("/customer/{customerId}") public Page<OrderResponse> byCustomer(@PathVariable Long customerId,@PageableDefault(size=20,sort="id",direction=Sort.Direction.DESC) Pageable pageable){return service.byCustomer(customerId,pageable);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public OrderResponse create(@Valid @RequestBody OrderRequest r){return service.create(r);}
 @PatchMapping("/{id}/status") public OrderResponse updateStatus(@PathVariable Long id,@Valid @RequestBody OrderStatusRequest r){return service.updateStatus(id,r.status());}
}
