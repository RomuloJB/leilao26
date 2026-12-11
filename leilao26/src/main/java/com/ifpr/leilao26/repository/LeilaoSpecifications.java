package com.ifpr.leilao26.repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import com.ifpr.leilao26.dto.LeilaoFiltroDTO;
import com.ifpr.leilao26.model.Leilao;

import jakarta.persistence.criteria.Predicate;

// Monta a consulta de leilões a partir dos filtros que vieram preenchidos.
// Cada filtro vira uma condição do WHERE; filtro vazio não entra na consulta.
public final class LeilaoSpecifications {

    private LeilaoSpecifications() {}

    public static Specification<Leilao> comFiltros(LeilaoFiltroDTO filtro) {
        return (root, query, cb) -> {
            List<Predicate> condicoes = new ArrayList<>();

            if (filtro.getTermo() != null && !filtro.getTermo().isBlank()) {
                String padrao = "%" + filtro.getTermo().trim().toLowerCase() + "%";
                condicoes.add(cb.or(
                    cb.like(cb.lower(root.<String>get("titulo")), padrao),
                    cb.like(cb.lower(root.<String>get("descricao")), padrao)));
            }

            if (filtro.getStatus() != null) {
                condicoes.add(cb.equal(root.get("status"), filtro.getStatus()));
            }

            if (filtro.getCategoriaId() != null) {
                condicoes.add(cb.equal(root.get("categoria").get("id"), filtro.getCategoriaId()));
            }

            if (filtro.getDataInicio() != null) {
                condicoes.add(cb.greaterThanOrEqualTo(
                    root.<LocalDateTime>get("dataHoraInicio"), filtro.getDataInicio().atStartOfDay()));
            }

            if (filtro.getDataFim() != null) {
                // "até o dia X" inclui o dia inteiro: termina antes da 00:00 do dia seguinte
                condicoes.add(cb.lessThan(
                    root.<LocalDateTime>get("dataHoraFim"), filtro.getDataFim().plusDays(1).atStartOfDay()));
            }

            return cb.and(condicoes.toArray(new Predicate[0]));
        };
    }
}
