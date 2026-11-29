package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.model.Customer;
import br.com.luisfillipe.pedidos.repository.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {
    public record CustomerRequest(@NotBlank @Size(max=120) String name,@Email @Size(max=180) String email){}
    public record CustomerView(Long id,String name,String email){}
    private final CustomerRepository repository;
    public CustomerController(CustomerRepository repository){this.repository=repository;}
    @GetMapping public List<CustomerView> list(){return repository.findAll().stream().map(this::view).toList();}
    @GetMapping("/{id}") public CustomerView get(@PathVariable Long id){return view(repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Cliente não encontrado: "+id)));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CustomerView create(@Valid @RequestBody CustomerRequest request){
        Customer c=new Customer(); c.setName(request.name().trim()); c.setEmail(request.email()==null?null:request.email().trim().toLowerCase()); return view(repository.save(c));
    }
    private CustomerView view(Customer c){return new CustomerView(c.getId(),c.getName(),c.getEmail());}
}
