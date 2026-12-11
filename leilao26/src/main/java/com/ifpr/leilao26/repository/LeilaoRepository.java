package com.ifpr.leilao26.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.model.Leilao;

// JpaSpecificationExecutor: permite a busca com filtros combinados (ver LeilaoSpecifications).
// As buscas por um único campo devolvem List porque vários leilões podem ter o mesmo valor.
@Repository
public interface LeilaoRepository extends JpaRepository<Leilao, Long>, JpaSpecificationExecutor<Leilao> {
    List<Leilao> findByTituloContainingIgnoreCase(String titulo);

    List<Leilao> findByDataHoraInicio(LocalDateTime dataHoraInicio);

    List<Leilao> findByDataHoraFim(LocalDateTime dataHoraFim);

    List<Leilao> findByStatus(StatusLeilao status);

    List<Leilao> findByValorIncremento(Float valorIncremento);

    List<Leilao> findByLanceMinimo(Float lanceMinimo);
}
