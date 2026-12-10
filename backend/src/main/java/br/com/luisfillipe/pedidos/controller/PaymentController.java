package br.com.luisfillipe.pedidos.controller;
import br.com.luisfillipe.pedidos.dto.*;import br.com.luisfillipe.pedidos.service.PaymentService;import jakarta.validation.Valid;import org.springframework.http.HttpStatus;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/payments") public class PaymentController {
 private final PaymentService service;public PaymentController(PaymentService s){service=s;}
 @PostMapping("/orders/{orderId}") @ResponseStatus(HttpStatus.CREATED) public PaymentResponse create(@PathVariable Long orderId,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody PaymentRequest r){return service.create(orderId,key,r);}
 @GetMapping("/{id}") public PaymentResponse get(@PathVariable Long id){return service.get(id);}
 @PostMapping("/{id}/sandbox/decision") @PreAuthorize("hasRole('ADMIN')") public PaymentResponse decision(@PathVariable Long id,@RequestParam boolean approve){return service.sandboxDecision(id,approve);}
}
