package com.ifpr.leilao26.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ifpr.leilao26.model.Lance;

@Repository
public interface LanceRepository extends JpaRepository<Lance, Long>{
    List<Lance> findByLeilaoIdOrderByValorLanceDescDataHoraAsc(Long leilaoId);

    List<Lance> findTop10ByLeilaoIdOrderByDataHoraDescIdDesc(Long leilaoId);

    Optional<Lance> findFirstByLeilaoIdOrderByValorLanceDesc(Long leilaoId);

    boolean existsByPessoaId(Long pessoaId);

    boolean existsByLeilaoId(Long leilaoId);

    Optional<Lance> findFirstByLeilaoIdOrderByDataHoraAsc(Long leilaoId);
}
