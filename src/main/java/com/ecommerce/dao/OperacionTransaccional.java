package com.ecommerce.dao;

import com.ecommerce.exception.EcommerceException;

@FunctionalInterface
public interface OperacionTransaccional<T> {
    T ejecutar() throws EcommerceException;
}
