package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.dto.LeilaoFiltroDTO;
import com.ifpr.leilao26.dto.LeilaoRequestDTO;
import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.CategoriaRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.LeilaoSpecifications;

@Service
public class LeilaoService {
    @Autowired private LeilaoRepository repo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PessoaPerfilService pessoaPerfilService;

    // Ao criar um leilão, quem anunciou passa de COMPRADOR para VENDEDOR.
    // Transacional: se a troca de perfil falhar, o leilão também não é salvo.
    @Transactional
    public Leilao criarLeilao(LeilaoRequestDTO dados, Pessoa vendedor) {
        Leilao leilao = new Leilao();
        preencher(leilao, dados);
        if (leilao.getStatus() == null) {
            leilao.setStatus(StatusLeilao.ABERTO);
        }
        leilao.setVendedor(vendedor);

        Leilao criado = repo.save(leilao);
        if (vendedor != null) {
            pessoaPerfilService.tornarVendedor(vendedor.getId());
        }
        return criado;
    }

    // O vendedor não muda na edição; o status só muda se vier no corpo.
    public Leilao atualizarLeilao(Long id, LeilaoRequestDTO dados) {
        Leilao existente = repo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Leilão não encontrado."));

        preencher(existente, dados);
        return repo.save(existente);
    }

    private void preencher(Leilao leilao, LeilaoRequestDTO dados) {
        Categoria categoria = categoriaRepo.findById(dados.getCategoriaId())
            .orElseThrow(() -> new IllegalArgumentException("Categoria não encontrada."));

        leilao.setTitulo(dados.getTitulo());
        leilao.setDescricao(dados.getDescricao());
        leilao.setDescricaoDetalhada(dados.getDescricaoDetalhada());
        leilao.setDataHoraInicio(dados.getDataHoraInicio());
        leilao.setDataHoraFim(dados.getDataHoraFim());
        leilao.setObservacao(dados.getObservacao());
        leilao.setValorIncremento(dados.getValorIncremento());
        leilao.setLanceMinimo(dados.getLanceMinimo());
        leilao.setCategoria(categoria);
        if (dados.getStatus() != null) {
            leilao.setStatus(dados.getStatus());
        }
    }

    // Busca com filtros combinados; sem nenhum filtro, devolve todos (ordenados pelo id).
    public List<Leilao> buscar(LeilaoFiltroDTO filtro) {
        return repo.findAll(LeilaoSpecifications.comFiltros(filtro), Sort.by("id"));
    }

    public List<Leilao> buscarTodos(){
        return repo.findAll();
    }

    public Leilao buscarPorId(Long id){
        return repo.findById(id).orElse(null);
    }

    public List<Leilao> buscarPorTitulo(String titulo){
        return repo.findByTituloContainingIgnoreCase(titulo);
    }

    public List<Leilao> buscarPorDataHoraInicio(LocalDateTime dataHoraInicio){
        return repo.findByDataHoraInicio(dataHoraInicio);
    }

    public List<Leilao> buscarPorDataHoraFim(LocalDateTime dataHoraFim){
        return repo.findByDataHoraFim(dataHoraFim);
    }

    public List<Leilao> buscarPorStatusLeilao(StatusLeilao status){
        return repo.findByStatus(status);
    }

    public List<Leilao> buscarPorValorIncremento(Float valorIncremento){
        return repo.findByValorIncremento(valorIncremento);
    }

    public List<Leilao> buscarPorLanceMinimo(Float lanceMinimo){
        return repo.findByLanceMinimo(lanceMinimo);
    }

    // Regra: só leilão ENCERRADO ou CANCELADO pode ser excluído — vale pro ADMIN também.
    // Quem (ADMIN / vendedor dono) pode chamar é checado no LeilaoController.verificarPermissao.
    public void excluirLeilao(Long id){
        Leilao leilao = repo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Leilão não encontrado."));

        if (!podeSerExcluido(leilao)) {
            throw new IllegalArgumentException(
                "Só é possível excluir leilões com status ENCERRADO ou CANCELADO. "
                + "Cancele ou encerre o leilão antes de excluí-lo.");
        }

        repo.delete(leilao);
    }

    public static boolean podeSerExcluido(Leilao leilao) {
        StatusLeilao status = leilao.getStatus();
        return status == StatusLeilao.ENCERRADO || status == StatusLeilao.CANCELADO;
    }
}
