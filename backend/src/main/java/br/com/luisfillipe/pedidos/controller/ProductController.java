package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.model.Product;
import br.com.luisfillipe.pedidos.repository.ProductRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    public record ProductRequest(@NotBlank @Size(max=160) String name,@NotNull @DecimalMin("0.01") BigDecimal price,@NotNull @PositiveOrZero Integer stock){}
    public record ProductView(Long id,String name,BigDecimal price,Integer stock){}
    private final ProductRepository repository;
    public ProductController(ProductRepository repository){this.repository=repository;}
    @GetMapping public List<ProductView> list(){return repository.findAll().stream().map(this::view).toList();}
    @GetMapping("/{id}") public ProductView get(@PathVariable Long id){return view(find(id));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProductView create(@Valid @RequestBody ProductRequest d){Product p=new Product();apply(d,p);return view(repository.save(p));}
    @PutMapping("/{id}") public ProductView update(@PathVariable Long id,@Valid @RequestBody ProductRequest d){Product p=find(id);apply(d,p);return view(repository.save(p));}
    private Product find(Long id){return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Produto não encontrado: "+id));}
    private void apply(ProductRequest d,Product p){p.setName(d.name().trim());p.setPrice(d.price());p.setStock(d.stock());}
    private ProductView view(Product p){return new ProductView(p.getId(),p.getName(),p.getPrice(),p.getStock());}
}
