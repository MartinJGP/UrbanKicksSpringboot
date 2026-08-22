package com.urban.kicks.servicios;

public interface ProductService {
    long countAll();
    long countLowStock(int threshold);
}

