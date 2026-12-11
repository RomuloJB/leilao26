package com.ifpr.leilao26.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.dto.CategoriaRequestDTO;
import com.ifpr.leilao26.exception.ConflitoException;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.CategoriaRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;

@Service
public class CategoriaService {
    @Autowired private CategoriaRepository repo;
    @Autowired private LeilaoRepository leilaoRepo;

    @Transactional
    public Categoria criarCategoria(CategoriaRequestDTO dados, Pessoa criador){
        String nome = dados.getNome().trim();
        if (repo.existsByNomeIgnoreCase(nome)) {
            throw new ConflitoException("Já existe uma categoria com o nome \"" + nome + "\".");
        }
        Categoria categoria = new Categoria();
        preencher(categoria, dados);
        categoria.setCriado_por(criador);
        return repo.save(categoria);
    }

    @Transactional
    public Categoria atualizarCategoria(Long id, CategoriaRequestDTO dados){
        Categoria existente = buscarPorId(id);
        String nome = dados.getNome().trim();
        if (repo.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflitoException("Já existe uma categoria com o nome \"" + nome + "\".");
        }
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
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Categoria não encontrada."));
    }

    public Categoria buscarPorNome(String nome){
        Categoria categoria = repo.findByNome(nome);
        if (categoria == null) {
            throw new RecursoNaoEncontradoException("Categoria não encontrada.");
        }
        return categoria;
    }

    @Transactional
    public void excluirCategoria(Long id){
        Categoria categoria = buscarPorId(id);
        if (leilaoRepo.existsByCategoriaId(id)) {
            throw new ConflitoException("Não é possível excluir a categoria \"" + categoria.getNome()
                + "\": existem leilões vinculados a ela.");
        }
        repo.delete(categoria);
        repo.flush();
    }
}
