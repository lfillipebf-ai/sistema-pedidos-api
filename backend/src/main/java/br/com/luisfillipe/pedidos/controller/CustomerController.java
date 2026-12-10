package br.com.luisfillipe.pedidos.controller;
import br.com.luisfillipe.pedidos.dto.CustomerRequest;import br.com.luisfillipe.pedidos.dto.CustomerResponse;import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;import br.com.luisfillipe.pedidos.model.Customer;import br.com.luisfillipe.pedidos.repository.CustomerRepository;import jakarta.validation.Valid;import org.springframework.data.domain.*;import org.springframework.data.web.PageableDefault;import org.springframework.http.HttpStatus;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/customers") public class CustomerController {
 private final CustomerRepository repository;public CustomerController(CustomerRepository r){repository=r;}
 @GetMapping public Page<CustomerResponse> list(@PageableDefault(size=20,sort="id",direction=Sort.Direction.DESC) Pageable pageable){return repository.findAll(pageable).map(this::toResponse);}
 @GetMapping("/{id}") public CustomerResponse get(@PathVariable Long id){return toResponse(repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Cliente não encontrado: "+id)));}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public CustomerResponse create(@Valid @RequestBody CustomerRequest request){Customer c=new Customer();c.setName(request.name().trim());c.setEmail(request.email()==null?null:request.email().trim().toLowerCase());return toResponse(repository.save(c));}
 private CustomerResponse toResponse(Customer c){return new CustomerResponse(c.getId(),c.getName(),c.getEmail());}
}
