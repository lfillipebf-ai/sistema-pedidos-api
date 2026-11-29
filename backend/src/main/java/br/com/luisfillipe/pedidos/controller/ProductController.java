package br.com.luisfillipe.pedidos.controller;

import br.com.luisfillipe.pedidos.dto.ProductRequest;
import br.com.luisfillipe.pedidos.dto.ProductResponse;
import br.com.luisfillipe.pedidos.exception.ResourceNotFoundException;
import br.com.luisfillipe.pedidos.model.Product;
import br.com.luisfillipe.pedidos.repository.ProductRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository repository;
    public ProductController(ProductRepository repository){this.repository=repository;}

    @GetMapping
    public List<ProductResponse> list(){return repository.findAll().stream().map(this::toResponse).toList();}

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id){return toResponse(find(id));}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request){
        Product product=new Product(); apply(request,product); return toResponse(repository.save(product));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id,@Valid @RequestBody ProductRequest request){
        Product product=find(id); apply(request,product); return toResponse(repository.save(product));
    }

    private Product find(Long id){return repository.findById(id).orElseThrow(()->new ResourceNotFoundException("Produto não encontrado: "+id));}
    private void apply(ProductRequest request,Product product){product.setName(request.name().trim());product.setPrice(request.price());product.setStock(request.stock());}
    private ProductResponse toResponse(Product product){return new ProductResponse(product.getId(),product.getName(),product.getPrice(),product.getStock());}
}
