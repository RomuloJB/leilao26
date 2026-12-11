package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.dto.LeilaoFiltroDTO;
import com.ifpr.leilao26.dto.LeilaoRequestDTO;
import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.CategoriaRepository;
import com.ifpr.leilao26.repository.LanceRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.LeilaoSpecifications;

@Service
public class LeilaoService {
    @Autowired private LeilaoRepository repo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private PessoaPerfilService pessoaPerfilService;
    @Autowired private LanceRepository lanceRepo;

    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void encerrarLeiloesVencidos() {
        repo.atualizarStatusDosVencidos(StatusLeilao.ABERTO, StatusLeilao.ENCERRADO, LocalDateTime.now());
    }

    @Transactional
    public Leilao criarLeilao(LeilaoRequestDTO dados, Pessoa vendedor) {
        Leilao leilao = new Leilao();
        preencher(leilao, dados);
        leilao.setStatus(StatusLeilao.ABERTO);
        leilao.setVendedor(vendedor);

        Leilao criado = repo.save(leilao);
        if (vendedor != null) {
            pessoaPerfilService.tornarVendedor(vendedor.getId());
        }
        return criado;
    }

    public Leilao atualizarLeilao(Long id, LeilaoRequestDTO dados, Pessoa solicitante) {
        Leilao existente = buscarPorId(id);
        boolean admin = solicitante.possuiPerfil(TipoPerfil.ADMIN);

        validarMudancaDeStatus(existente.statusEfetivo(), dados.getStatus(), admin);
        validarAlteracaoComLances(existente, dados);

        preencher(existente, dados);
        if (dados.getStatus() != null) {
            existente.setStatus(dados.getStatus());
        }
        return repo.save(existente);
    }

    private void validarMudancaDeStatus(StatusLeilao atual, StatusLeilao novo, boolean admin) {
        if (novo == null || novo == atual || admin) {
            return;
        }

        boolean finalizando = novo == StatusLeilao.ENCERRADO || novo == StatusLeilao.CANCELADO;
        boolean emAndamento = atual == StatusLeilao.ABERTO || atual == StatusLeilao.EM_ANALISE;

        if (!finalizando || !emAndamento) {
            throw new RegraNegocioException(
                "Você só pode encerrar ou cancelar um leilão em andamento. "
                + "As demais mudanças de status são feitas pela administração.");
        }
    }

    private void validarAlteracaoComLances(Leilao existente, LeilaoRequestDTO dados) {
        if (!lanceRepo.existsByLeilaoId(existente.getId())) {
            return;
        }

        boolean alterouCondicoes = !Objects.equals(existente.getLanceMinimo(), dados.getLanceMinimo())
            || !Objects.equals(existente.getValorIncremento(), dados.getValorIncremento())
            || !mesmoMinuto(existente.getDataHoraInicio(), dados.getDataHoraInicio())
            || !mesmoMinuto(existente.getDataHoraFim(), dados.getDataHoraFim());

        if (alterouCondicoes) {
            throw new RegraNegocioException(
                "Este leilão já recebeu lances: lance mínimo, incremento e datas não podem mais ser alterados.");
        }
    }

    private boolean mesmoMinuto(LocalDateTime atual, LocalDateTime novo) {
        if (atual == null || novo == null) {
            return atual == novo;
        }
        return atual.truncatedTo(ChronoUnit.MINUTES).equals(novo.truncatedTo(ChronoUnit.MINUTES));
    }

    private void preencher(Leilao leilao, LeilaoRequestDTO dados) {
        Categoria categoria = categoriaRepo.findById(dados.getCategoriaId())
            .orElseThrow(() -> new RegraNegocioException("Categoria não encontrada."));

        leilao.setTitulo(dados.getTitulo());
        leilao.setDescricao(dados.getDescricao());
        leilao.setDescricaoDetalhada(dados.getDescricaoDetalhada());
        leilao.setDataHoraInicio(dados.getDataHoraInicio());
        leilao.setDataHoraFim(dados.getDataHoraFim());
        leilao.setObservacao(dados.getObservacao());
        leilao.setValorIncremento(dados.getValorIncremento());
        leilao.setLanceMinimo(dados.getLanceMinimo());
        leilao.setCategoria(categoria);
    }

    public List<Leilao> buscar(LeilaoFiltroDTO filtro) {
        return repo.findAll(LeilaoSpecifications.comFiltros(filtro), Sort.by("id"));
    }

    public List<Leilao> buscarTodos(){
        return repo.findAll();
    }

    public Leilao buscarPorId(Long id){
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Leilão não encontrado."));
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

    public void excluirLeilao(Long id){
        Leilao leilao = buscarPorId(id);

        if (!podeSerExcluido(leilao)) {
            throw new RegraNegocioException(
                "Só é possível excluir leilões com status ENCERRADO ou CANCELADO. "
                + "Cancele ou encerre o leilão antes de excluí-lo.");
        }

        repo.delete(leilao);
    }

    public static boolean podeSerExcluido(Leilao leilao) {
        StatusLeilao status = leilao.statusEfetivo();
        return status == StatusLeilao.ENCERRADO || status == StatusLeilao.CANCELADO;
    }
}
