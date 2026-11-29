package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.dto.CustomerRequest;
import br.com.luisfillipe.pedidos.dto.CustomerResponse;
import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;
import br.com.luisfillipe.pedidos.model.Customer;
import br.com.luisfillipe.pedidos.repository.CustomerRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    private final CustomerRepository repository;
    public CustomerController(CustomerRepository repository){this.repository=repository;}

    @GetMapping
    public List<CustomerResponse> list(){return repository.findAll().stream().map(this::toResponse).toList();}

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable Long id){
        return toResponse(repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Cliente não encontrado: "+id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request){
        Customer customer=new Customer();
        customer.setName(request.name().trim());
        customer.setEmail(request.email()==null?null:request.email().trim().toLowerCase());
        return toResponse(repository.save(customer));
    }

    private CustomerResponse toResponse(Customer customer){return new CustomerResponse(customer.getId(),customer.getName(),customer.getEmail());}
}
