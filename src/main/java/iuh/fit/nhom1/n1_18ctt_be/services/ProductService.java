package iuh.fit.nhom1.n1_18ctt_be.services;

import iuh.fit.nhom1.n1_18ctt_be.models.Product;
import iuh.fit.nhom1.n1_18ctt_be.models.ProductPrice;

import java.util.List;
import java.util.Optional;

public interface ProductService {
    List<Product> findAllProducts();
    
    List<Product> findActiveProducts();
    
    Optional<ProductPrice> getCurrentPrice(Product product);
}