package com.ifpr.leilao26;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Lance;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.repository.CategoriaRepository;
import com.ifpr.leilao26.repository.LanceRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;
import com.ifpr.leilao26.repository.PessoaRepository;
import com.ifpr.leilao26.service.LeilaoService;

import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FluxoLeilaoTest {

    @Autowired private MockMvc mvc;
    @Autowired private PessoaRepository pessoaRepo;
    @Autowired private PerfilRepository perfilRepo;
    @Autowired private PessoaPerfilRepository pessoaPerfilRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private LeilaoRepository leilaoRepo;
    @Autowired private LanceRepository lanceRepo;
    @Autowired private LeilaoService leilaoService;
    @Autowired private BCryptPasswordEncoder encoder;
    @Autowired private EntityManager entityManager;

    private Pessoa admin;
    private Pessoa comprador;
    private Pessoa vendedor;
    private Categoria categoria;
    private LocalDateTime agora;

    @BeforeEach
    void preparar() {
        agora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        admin = criarPessoa("fluxo_admin", TipoPerfil.ADMIN);
        comprador = criarPessoa("fluxo_comprador", TipoPerfil.COMPRADOR);
        vendedor = criarPessoa("fluxo_vendedor", TipoPerfil.VENDEDOR);

        categoria = new Categoria();
        categoria.setNome("fluxo_categoria");
        categoria = categoriaRepo.save(categoria);
    }

    @Test
    void compradorLogadoComTokenConsegueDarLanceEmLeilaoNoPrazo() throws Exception {
        Leilao leilao = criarLeilao(StatusLeilao.ABERTO, agora.minusHours(1), agora.plusDays(1));
        String token = login("fluxo_comprador");

        mvc.perform(post("/lance/registrar")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"leilaoId\": %d, \"valorLance\": 100.0}".formatted(leilao.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.valorLance").value(100.0));

        entityManager.flush();
        entityManager.clear();

        mvc.perform(get("/leilao/buscar/id/" + leilao.getId()))
            .andExpect(jsonPath("$.maiorLance").value(100.0))
            .andExpect(jsonPath("$.totalLances").value(1));
    }

    @Test
    void leilaoComPrazoEsgotadoApareceComoEncerrado() throws Exception {
        Leilao vencido = criarLeilao(StatusLeilao.ABERTO, agora.minusDays(3), agora.minusDays(1));

        mvc.perform(get("/leilao/buscar/id/" + vencido.getId()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ENCERRADO"));
    }

    @Test
    void tarefaAgendadaGravaEncerradoNoBanco() {
        Leilao vencido = criarLeilao(StatusLeilao.ABERTO, agora.minusDays(3), agora.minusDays(1));
        Leilao noPrazo = criarLeilao(StatusLeilao.ABERTO, agora.minusHours(1), agora.plusDays(1));
        entityManager.flush();

        leilaoService.encerrarLeiloesVencidos();
        entityManager.clear();

        assertEquals(StatusLeilao.ENCERRADO, leilaoRepo.findById(vencido.getId()).orElseThrow().getStatus());
        assertEquals(StatusLeilao.ABERTO, leilaoRepo.findById(noPrazo.getId()).orElseThrow().getStatus());
    }

    @Test
    void adminExcluiLeilaoComPrazoEsgotadoMesmoComLances() throws Exception {
        Leilao vencido = criarLeilao(StatusLeilao.ABERTO, agora.minusDays(3), agora.minusDays(1));
        Lance lance = new Lance();
        lance.setLeilao(vencido);
        lance.setPessoa(comprador);
        lance.setValorLance(120f);
        lance.setDataHora(agora.minusDays(2));
        lanceRepo.save(lance);
        entityManager.flush();
        entityManager.clear();

        mvc.perform(delete("/leilao/excluir/" + vencido.getId()).with(user(admin)))
            .andExpect(status().isNoContent());

        assertFalse(leilaoRepo.existsById(vencido.getId()));
    }

    @Test
    void leilaoNoPrazoAindaNaoPodeSerExcluido() throws Exception {
        Leilao noPrazo = criarLeilao(StatusLeilao.ABERTO, agora.minusHours(1), agora.plusDays(1));

        mvc.perform(delete("/leilao/excluir/" + noPrazo.getId()).with(user(admin)))
            .andExpect(status().isBadRequest());
    }

    private String login(String username) throws Exception {
        String resposta = mvc.perform(post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\": \"%s\", \"senha\": \"senha123\"}".formatted(username)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    private Leilao criarLeilao(StatusLeilao status, LocalDateTime inicio, LocalDateTime fim) {
        Leilao leilao = new Leilao();
        leilao.setTitulo("Leilão de teste");
        leilao.setDescricao("Descrição com mais de dez caracteres");
        leilao.setDataHoraInicio(inicio);
        leilao.setDataHoraFim(fim);
        leilao.setStatus(status);
        leilao.setValorIncremento(10f);
        leilao.setLanceMinimo(100f);
        leilao.setCategoria(categoria);
        leilao.setVendedor(vendedor);
        return leilaoRepo.save(leilao);
    }

    private Pessoa criarPessoa(String username, TipoPerfil tipo) {
        Pessoa pessoa = new Pessoa();
        pessoa.setUsername(username);
        pessoa.setEmail(username + "@teste.com");
        pessoa.setSenha(encoder.encode("senha123"));
        pessoa.setAtivo(true);
        pessoa = pessoaRepo.save(pessoa);

        PessoaPerfil vinculo = new PessoaPerfil();
        vinculo.setPessoa(pessoa);
        vinculo.setPerfil(perfilRepo.findByTipo(tipo).orElseThrow());
        pessoaPerfilRepo.save(vinculo);
        pessoa.setPerfis(new ArrayList<>(List.of(vinculo)));
        return pessoa;
    }
}
