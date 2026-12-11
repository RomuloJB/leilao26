package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Lance;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.LanceRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;

@Service
public class LanceService {
    @Autowired private LanceRepository repo;
    @Autowired private LeilaoRepository leilaoRepo;

    @Transactional
    public Lance registrarLance(Long leilaoId, Float valorLance, Pessoa comprador) {
        Leilao leilao = leilaoRepo.findById(leilaoId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Leilão não encontrado."));

        LocalDateTime agora = LocalDateTime.now();

        if (leilao.getStatus() != StatusLeilao.ABERTO) {
            throw new RegraNegocioException("Este leilão não está aceitando lances.");
        }

        if (leilao.getDataHoraInicio() != null && agora.isBefore(leilao.getDataHoraInicio())) {
            throw new RegraNegocioException("Este leilão ainda não começou.");
        }

        if (leilao.getDataHoraFim() != null && !agora.isBefore(leilao.getDataHoraFim())) {
            throw new RegraNegocioException("O prazo deste leilão já terminou.");
        }

        if (leilao.getVendedor() != null && leilao.getVendedor().getId().equals(comprador.getId())) {
            throw new RegraNegocioException("Você não pode dar lance no seu próprio leilão.");
        }

        Float valorMinimoPermitido = calcularValorMinimoPermitido(leilao);
        if (valorLance < valorMinimoPermitido) {
            throw new RegraNegocioException(
                String.format("O lance deve ser de no mínimo R$ %.2f.", valorMinimoPermitido));
        }

        Lance lance = new Lance();
        lance.setLeilao(leilao);
        lance.setPessoa(comprador);
        lance.setValorLance(valorLance);
        lance.setDataHora(agora);
        return repo.save(lance);
    }

    public Float calcularValorMinimoPermitido(Leilao leilao) {
        Optional<Lance> maiorLance = repo.findFirstByLeilaoIdOrderByValorLanceDesc(leilao.getId());
        if (maiorLance.isEmpty()) {
            return leilao.getLanceMinimo();
        }
        float incremento = leilao.getValorIncremento() != null ? leilao.getValorIncremento() : 0f;
        return Math.max(leilao.getLanceMinimo(), maiorLance.get().getValorLance() + incremento);
    }

    public List<Lance> buscarPorLeilao(Long leilaoId) {
        return repo.findByLeilaoIdOrderByValorLanceDescDataHoraAsc(leilaoId);
    }

    public List<Lance> buscarRecentesPorLeilao(Long leilaoId) {
        return repo.findTop10ByLeilaoIdOrderByDataHoraDescIdDesc(leilaoId);
    }

    public List<Lance> buscarTodos(){
        return repo.findAll();
    }

    public Lance buscarPorId(Long id){
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Lance não encontrado."));
    }

    public void excluirLance(Long id){
        repo.delete(buscarPorId(id));
    }
}
