package com.ifpr.leilao26.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.CategoriaRequestDTO;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.CategoriaRepository;

@Service
public class CategoriaService {
    @Autowired private CategoriaRepository repo;

    public Categoria criarCategoria(CategoriaRequestDTO dados, Pessoa criador){
        Categoria categoria = new Categoria();
        preencher(categoria, dados);
        categoria.setCriado_por(criador);
        return repo.save(categoria);
    }

    // Atualiza só os campos editáveis; quem criou e os leilões vinculados continuam iguais.
    public Categoria atualizarCategoria(Long id, CategoriaRequestDTO dados){
        Categoria existente = repo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada."));
        preencher(existente, dados);
        return repo.save(existente);
    }

    private void preencher(Categoria categoria, CategoriaRequestDTO dados) {
        categoria.setNome(dados.getNome().trim());
        categoria.setObservacao(dados.getObservacao());
        categoria.setIcone(dados.getIcone());
    }

    public List<Categoria> buscarTodos(){
        return repo.findAll();
    }

    public Categoria buscarPorId(Long id){
        return repo.findById(id).orElse(null);
    }

    public Categoria buscarPorNome(String nome){
        return repo.findByNome(nome);
    }

    public void excluirCategoria(Long id){
        repo.deleteById(id);
    }
}
