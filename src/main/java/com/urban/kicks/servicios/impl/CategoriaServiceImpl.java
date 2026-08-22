package com.urban.kicks.servicios.impl;

import com.urban.kicks.Modelos.Categoria;
import com.urban.kicks.repositorios.CategoriaRepository;
import com.urban.kicks.servicios.CategoriaService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaServiceImpl(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public List<Categoria> listarTodas() {
        return categoriaRepository.findAll();
    }
}