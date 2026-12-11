package com.ifpr.leilao26;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.Categoria;
import com.ifpr.leilao26.model.Feedback;
import com.ifpr.leilao26.model.Imagem;
import com.ifpr.leilao26.model.Lance;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pagamento;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.repository.CategoriaRepository;
import com.ifpr.leilao26.repository.FeedbackRepository;
import com.ifpr.leilao26.repository.ImagemRepository;
import com.ifpr.leilao26.repository.LanceRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.PagamentoRepository;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;
import com.ifpr.leilao26.repository.PessoaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SegurancaOwaspTest {

    private static final byte[] PNG_VALIDO = {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'
    };

    @Autowired private MockMvc mvc;
    @Autowired private PessoaRepository pessoaRepo;
    @Autowired private PerfilRepository perfilRepo;
    @Autowired private PessoaPerfilRepository pessoaPerfilRepo;
    @Autowired private CategoriaRepository categoriaRepo;
    @Autowired private LeilaoRepository leilaoRepo;
    @Autowired private LanceRepository lanceRepo;
    @Autowired private PagamentoRepository pagamentoRepo;
    @Autowired private FeedbackRepository feedbackRepo;
    @Autowired private ImagemRepository imagemRepo;
    @Autowired private BCryptPasswordEncoder encoder;

    private Pessoa admin;
    private Pessoa comprador;
    private Pessoa outro;
    private Pessoa vendedor;
    private Categoria categoria;
    private Leilao leilaoAberto;
    private LocalDateTime agora;

    @BeforeEach
    void preparar() {
        agora = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        admin = criarPessoa("owasp_admin", TipoPerfil.ADMIN);
        comprador = criarPessoa("owasp_comprador", TipoPerfil.COMPRADOR);
        outro = criarPessoa("owasp_outro", TipoPerfil.COMPRADOR);
        vendedor = criarPessoa("owasp_vendedor", TipoPerfil.VENDEDOR);

        categoria = new Categoria();
        categoria.setNome("owasp_categoria");
        categoria = categoriaRepo.save(categoria);

        leilaoAberto = criarLeilao(StatusLeilao.ABERTO, agora.minusHours(1), agora.plusDays(1));
    }

    @Test
    void pagamentoNasceComoPendenteMesmoQueOClienteMandeOutroStatus() throws Exception {
        mvc.perform(post("/pagamento/registrar").with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"valor\": 150.0, \"status\": \"PAGO\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void usuarioNaoVeNemAlteraPagamentoDeOutro() throws Exception {
        Pagamento pagamento = criarPagamento(comprador);
        String corpo = "{\"valor\": 0.01, \"status\": \"PAGO\"}";

        mvc.perform(get("/pagamento/buscar/id/" + pagamento.getId()).with(user(outro)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/pagamento/buscar").with(user(outro)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/pagamento/atualizar/" + pagamento.getId()).with(user(outro))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isForbidden());
        mvc.perform(put("/pagamento/atualizar/" + pagamento.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/pagamento/excluir/" + pagamento.getId()).with(user(outro)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/pagamento/buscar/id/" + pagamento.getId()).with(user(comprador)))
            .andExpect(status().isOk());
        mvc.perform(get("/pagamento/buscar/id/" + pagamento.getId()).with(user(admin)))
            .andExpect(status().isOk());
        mvc.perform(put("/pagamento/atualizar/" + pagamento.getId()).with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAGO"));
    }

    @Test
    void somenteOAutorOuAdminAlteraOuExcluiFeedback() throws Exception {
        Feedback feedback = criarFeedback(comprador, vendedor);
        String corpo = "{\"destinatarioId\": %d, \"nota\": 1, \"comentario\": \"editado\"}"
            .formatted(vendedor.getId());

        mvc.perform(put("/feedback/atualizar/" + feedback.getId()).with(user(outro))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isForbidden());
        mvc.perform(delete("/feedback/excluir/" + feedback.getId()).with(user(vendedor)))
            .andExpect(status().isForbidden());

        mvc.perform(put("/feedback/atualizar/" + feedback.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nota").value(1));
        mvc.perform(delete("/feedback/excluir/" + feedback.getId()).with(user(admin)))
            .andExpect(status().isNoContent());
    }

    @Test
    void ninguemAvaliaASiMesmo() throws Exception {
        mvc.perform(post("/feedback/registrar").with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"destinatarioId\": %d, \"nota\": 5}".formatted(comprador.getId())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Você não pode avaliar a si mesmo."));
    }

    @Test
    void uploadRecusaArquivoQueNaoEImagemMesmoComTipoDeImagem() throws Exception {
        MockMultipartFile html = new MockMultipartFile("arquivo", "foto.png", "image/png",
            "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));

        mvc.perform(multipart("/imagem/upload").file(html)
                .param("leilaoId", leilaoAberto.getId().toString()).with(user(vendedor)))
            .andExpect(status().isBadRequest());
        assertEquals(0, imagemRepo.findByLeilaoId(leilaoAberto.getId()).size());
    }

    @Test
    void imagemValidaGuardaOTipoRealESaiComCabecalhosQueBloqueiamScript() throws Exception {
        MockMultipartFile png = new MockMultipartFile("arquivo", "foto.png", "text/html", PNG_VALIDO);

        mvc.perform(multipart("/imagem/upload").file(png)
                .param("leilaoId", leilaoAberto.getId().toString()).with(user(vendedor)))
            .andExpect(status().isCreated());

        Imagem salva = imagemRepo.findByLeilaoId(leilaoAberto.getId()).get(0);
        assertEquals(MediaType.IMAGE_PNG_VALUE, salva.getTipoConteudo());

        mvc.perform(get("/imagem/arquivo/" + salva.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.IMAGE_PNG))
            .andExpect(header().string("Content-Security-Policy", "default-src 'none'; sandbox"));
    }

    @Test
    void arquivoAntigoQueNaoEImagemEBaixadoComoAnexo() throws Exception {
        Imagem antiga = new Imagem();
        antiga.setArquivo("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        antiga.setTipoConteudo("text/html");
        antiga.setLeilao(leilaoAberto);
        antiga = imagemRepo.save(antiga);

        mvc.perform(get("/imagem/arquivo/" + antiga.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
            .andExpect(header().string("Content-Disposition", startsWith("attachment")));
    }

    @Test
    void lanceSoEAceitoComLeilaoAbertoEDentroDoPeriodo() throws Exception {
        Leilao prazoEsgotado = criarLeilao(StatusLeilao.ABERTO, agora.minusDays(2), agora.minusDays(1));
        Leilao naoComecou = criarLeilao(StatusLeilao.ABERTO, agora.plusDays(1), agora.plusDays(2));
        Leilao emAnalise = criarLeilao(StatusLeilao.EM_ANALISE, agora.minusHours(1), agora.plusDays(1));

        mvc.perform(lance(prazoEsgotado))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("O prazo deste leilão já terminou."));
        mvc.perform(lance(naoComecou))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Este leilão ainda não começou."));
        mvc.perform(lance(emAnalise))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Este leilão não está aceitando lances."));

        mvc.perform(lance(leilaoAberto))
            .andExpect(status().isCreated());
    }

    @Test
    void leilaoCriadoSempreNasceAbertoMesmoPedindoOutroStatus() throws Exception {
        mvc.perform(post("/leilao/registrar").with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ENCERRADO", 100f, agora.plusHours(1), agora.plusDays(1))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("ABERTO"));
    }

    @Test
    void vendedorSoEncerraOuCancelaENaoReabreLeilao() throws Exception {
        Leilao encerrado = criarLeilao(StatusLeilao.ENCERRADO, agora.minusDays(2), agora.minusDays(1));

        mvc.perform(put("/leilao/atualizar/" + encerrado.getId()).with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, encerrado.getDataHoraInicio(), encerrado.getDataHoraFim())))
            .andExpect(status().isBadRequest());

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("CANCELADO", 100f, leilaoAberto.getDataHoraInicio(), leilaoAberto.getDataHoraFim())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELADO"));

        mvc.perform(put("/leilao/atualizar/" + encerrado.getId()).with(user(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, agora.minusHours(1), agora.plusDays(1))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ABERTO"));
    }

    @Test
    void depoisDoPrimeiroLanceSoOsValoresFicamTravados() throws Exception {
        Lance lance = new Lance();
        lance.setLeilao(leilaoAberto);
        lance.setPessoa(comprador);
        lance.setValorLance(100f);
        lance.setDataHora(agora);
        lanceRepo.save(lance);
        LocalDateTime inicio = leilaoAberto.getDataHoraInicio();

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 50f, inicio, leilaoAberto.getDataHoraFim())))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(
                "Este leilão já recebeu lances: o lance mínimo e o incremento não podem mais ser alterados."));

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, inicio, agora.plusDays(5))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dataHoraFim").value(startsWith(agora.plusDays(5).toLocalDate().toString())));

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, inicio, agora.plusDays(10))))
            .andExpect(status().isOk());

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(vendedor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, agora.plusHours(1), agora.plusDays(10))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(startsWith("O início não pode ficar depois do primeiro lance")));

        mvc.perform(put("/leilao/atualizar/" + leilaoAberto.getId()).with(user(outro))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoLeilao("ABERTO", 100f, inicio, agora.plusDays(20))))
            .andExpect(status().isForbidden());
    }

    private RequestBuilder lance(Leilao leilao) {
        return post("/lance/registrar").with(user(comprador))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"leilaoId\": %d, \"valorLance\": 150.0}".formatted(leilao.getId()));
    }

    private String corpoLeilao(String status, float lanceMinimo, LocalDateTime inicio, LocalDateTime fim) {
        return """
            {"titulo": "Leilão de teste", "descricao": "Descrição com mais de dez caracteres",
             "dataHoraInicio": "%s", "dataHoraFim": "%s", "status": "%s",
             "valorIncremento": 10.0, "lanceMinimo": %s, "categoriaId": %d}
            """.formatted(inicio, fim, status, lanceMinimo, categoria.getId());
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

    private Pagamento criarPagamento(Pessoa dono) {
        Pagamento pagamento = new Pagamento();
        pagamento.setValor(150f);
        pagamento.setStatus("PENDENTE");
        pagamento.setPessoa(dono);
        pagamento.setDataHora(agora);
        return pagamentoRepo.save(pagamento);
    }

    private Feedback criarFeedback(Pessoa autor, Pessoa destinatario) {
        Feedback feedback = new Feedback();
        feedback.setAutor(autor);
        feedback.setDestinatario(destinatario);
        feedback.setNota(5);
        feedback.setDataHora(agora);
        return feedbackRepo.save(feedback);
    }

    private Pessoa criarPessoa(String username, TipoPerfil tipo) {
        Pessoa pessoa = new Pessoa();
        pessoa.setUsername(username);
        pessoa.setEmail(username + "@teste.com");
        pessoa.setSenha(encoder.encode("senha123"));
        pessoa = pessoaRepo.save(pessoa);

        PessoaPerfil vinculo = new PessoaPerfil();
        vinculo.setPessoa(pessoa);
        vinculo.setPerfil(perfilRepo.findByTipo(tipo).orElseThrow());
        pessoaPerfilRepo.save(vinculo);
        pessoa.setPerfis(new ArrayList<>(List.of(vinculo)));
        return pessoa;
    }
}
