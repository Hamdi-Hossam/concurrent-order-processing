package com.example.concurrent_order_processing.product.service;

import com.example.concurrent_order_processing.common.exception.BusinessRuleException;
import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.inventory.entity.Inventory;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.product.dto.CreateProductRequest;
import com.example.concurrent_order_processing.product.dto.ProductResponse;
import com.example.concurrent_order_processing.product.dto.UpdateProductRequest;
import com.example.concurrent_order_processing.product.entity.Product;
import com.example.concurrent_order_processing.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public ProductResponse createProduct(CreateProductRequest request) {
        String productName = normalizeProductName(request.name());

        validateProductNameIsUnique(productName);

        Product product = createProductEntity(
                request,
                productName
        );

        Product savedProduct = productRepository.save(product);

        Inventory inventory = createInventoryEntity(
                savedProduct,
                request.initialAvailableQuantity()
        );

        Inventory savedInventory = inventoryRepository.save(inventory);

        return toProductResponse(savedProduct, savedInventory);
    }

    @Override
    public ProductResponse updateProduct(
            UUID productId,
            UpdateProductRequest request
    ) {
        Product product = findProductById(productId);

        String productName = normalizeProductName(request.name());

        validateProductNameIsUniqueForUpdate(
                productName,
                productId
        );

        updateProductFields(
                product,
                request,
                productName
        );

        Inventory inventory = findInventoryByProductId(productId);

        return toProductResponse(product, inventory);
    }

    @Override
    public void deactivateProduct(UUID productId) {
        Product product = findProductById(productId);

        product.setActive(false);
    }

    @Override
    public void activateProduct(UUID productId) {
        Product product = findProductById(productId);

        product.setActive(true);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(UUID productId) {
        Product product = findProductById(productId);

        return toProductResponseWithInventory(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getActiveProductById(UUID productId) {
        Product product = productRepository.findByIdAndActiveTrue(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        return toProductResponseWithInventory(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getActiveProducts(Pageable pageable) {
        return productRepository
                .findByActiveTrue(pageable)
                .map(this::toProductResponseWithInventory);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository
                .findAll(pageable)
                .map(this::toProductResponseWithInventory);
    }

    private Product findProductById(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));
    }

    private Inventory findInventoryByProductId(UUID productId) {
        return inventoryRepository.findByProduct_Id(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Inventory not found"));
    }

    private String normalizeProductName(String name) {
        return name.trim();
    }

    private void validateProductNameIsUnique(String productName) {
        if (productRepository.existsByNameIgnoreCase(productName)) {
            throw new BusinessRuleException("Product name already exists");
        }
    }

    private void validateProductNameIsUniqueForUpdate(
            String productName,
            UUID productId
    ) {
        if (productRepository.existsByNameIgnoreCaseAndIdNot(
                productName,
                productId
        )) {
            throw new BusinessRuleException("Product name already exists");
        }
    }

    private Product createProductEntity(
            CreateProductRequest request,
            String productName
    ) {
        Product product = new Product();

        product.setName(productName);
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setActive(true);

        return product;
    }

    private Inventory createInventoryEntity(
            Product product,
            Integer initialAvailableQuantity
    ) {
        Inventory inventory = new Inventory();

        inventory.setProduct(product);
        inventory.setAvailableQuantity(initialAvailableQuantity);
        inventory.setReservedQuantity(0);

        return inventory;
    }

    private void updateProductFields(
            Product product,
            UpdateProductRequest request,
            String productName
    ) {
        product.setName(productName);
        product.setDescription(request.description());
        product.setPrice(request.price());
    }

    private ProductResponse toProductResponseWithInventory(Product product) {
        Inventory inventory = findInventoryByProductId(product.getId());

        return toProductResponse(product, inventory);
    }

    private ProductResponse toProductResponse(
            Product product,
            Inventory inventory
    ) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getActive(),
                inventory.getAvailableQuantity(),
                inventory.getReservedQuantity()
        );
    }
}