package org.example.projeto.inventory.api;

import jakarta.validation.Valid;
import java.util.List;
import org.example.projeto.inventory.application.CreateProductCommand;
import org.example.projeto.inventory.application.ProductService;
import org.example.projeto.inventory.domain.Product;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
        Product product = productService.create(new CreateProductCommand(
                request.sku(),
                request.name(),
                request.stockQuantity()
        ));
        return ProductResponse.from(product);
    }

    @GetMapping
    public List<ProductResponse> list() {
        return productService.listAll().stream().map(ProductResponse::from).toList();
    }
}
