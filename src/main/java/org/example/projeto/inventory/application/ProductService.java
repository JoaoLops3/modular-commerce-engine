package org.example.projeto.inventory.application;

import java.util.List;
import org.example.projeto.inventory.domain.Product;
import org.example.projeto.inventory.infrastructure.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product create(CreateProductCommand command) {
        if (command.stockQuantity() < 0) {
            throw new IllegalArgumentException("stockQuantity não pode ser negativo");
        }
        if (productRepository.existsBySku(command.sku())) {
            throw new IllegalArgumentException("SKU já cadastrado: " + command.sku());
        }
        return productRepository.save(new Product(command.sku(), command.name(), command.stockQuantity()));
    }

    @Transactional(readOnly = true)
    public List<Product> listAll() {
        return productRepository.findAll();
    }
}
