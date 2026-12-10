package br.com.luisfillipe.pedidos.controller;
import br.com.luisfillipe.pedidos.dto.ProductRequest;import br.com.luisfillipe.pedidos.dto.ProductResponse;import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;import br.com.luisfillipe.pedidos.model.Product;import br.com.luisfillipe.pedidos.repository.ProductRepository;import jakarta.validation.Valid;import org.springframework.data.domain.*;import org.springframework.data.web.PageableDefault;import org.springframework.http.HttpStatus;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/products") public class ProductController {
 private final ProductRepository repository;public ProductController(ProductRepository r){repository=r;}
 @GetMapping public Page<ProductResponse> list(@PageableDefault(size=20,sort="id",direction=Sort.Direction.DESC) Pageable pageable){return repository.findAll(pageable).map(this::toResponse);}
 @GetMapping("/{id}") public ProductResponse get(@PathVariable Long id){return toResponse(find(id));}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductResponse create(@Valid @RequestBody ProductRequest r){Product p=new Product();apply(r,p);return toResponse(repository.save(p));}
 @PutMapping("/{id}") public ProductResponse update(@PathVariable Long id,@Valid @RequestBody ProductRequest r){Product p=find(id);apply(r,p);return toResponse(repository.save(p));}
 private Product find(Long id){return repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Produto não encontrado: "+id));}
 private void apply(ProductRequest r,Product p){p.setName(r.name().trim());p.setPrice(r.price());p.setStock(r.stock());}
 private ProductResponse toResponse(Product p){return new ProductResponse(p.getId(),p.getName(),p.getPrice(),p.getStock());}
}
