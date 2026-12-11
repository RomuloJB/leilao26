package com.ifpr.leilao26.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.model.Leilao;

@Repository
public interface LeilaoRepository extends JpaRepository<Leilao, Long>, JpaSpecificationExecutor<Leilao> {
    List<Leilao> findByTituloContainingIgnoreCase(String titulo);

    List<Leilao> findByDataHoraInicio(LocalDateTime dataHoraInicio);

    List<Leilao> findByDataHoraFim(LocalDateTime dataHoraFim);

    List<Leilao> findByStatus(StatusLeilao status);

    List<Leilao> findByValorIncremento(Float valorIncremento);

    List<Leilao> findByLanceMinimo(Float lanceMinimo);

    boolean existsByVendedorId(Long vendedorId);

    boolean existsByCategoriaId(Long categoriaId);

    @Modifying
    @Query("UPDATE Leilao l SET l.status = :novoStatus WHERE l.status = :statusAtual AND l.dataHoraFim <= :agora")
    int atualizarStatusDosVencidos(@Param("statusAtual") StatusLeilao statusAtual,
                                   @Param("novoStatus") StatusLeilao novoStatus,
                                   @Param("agora") LocalDateTime agora);
}
