package com.ifpr.leilao26;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.Perfil;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;
import com.ifpr.leilao26.repository.PessoaRepository;
import com.ifpr.leilao26.service.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ControleAcessoTest {

    @Autowired private MockMvc mvc;
    @Autowired private PessoaRepository pessoaRepo;
    @Autowired private PerfilRepository perfilRepo;
    @Autowired private PessoaPerfilRepository pessoaPerfilRepo;
    @Autowired private BCryptPasswordEncoder encoder;
    @Autowired private JwtService jwtService;

    private Pessoa admin;
    private Pessoa comprador;
    private Pessoa outro;

    @BeforeEach
    void preparar() {
        admin = criarPessoa("tca_admin", TipoPerfil.ADMIN);
        comprador = criarPessoa("tca_comprador", TipoPerfil.COMPRADOR);
        outro = criarPessoa("tca_outro", TipoPerfil.COMPRADOR);
    }

    private Pessoa criarPessoa(String username, TipoPerfil tipo) {
        Pessoa pessoa = new Pessoa();
        pessoa.setUsername(username);
        pessoa.setEmail(username + "@teste.com");
        pessoa.setSenha(encoder.encode("senha123"));
        pessoa = pessoaRepo.save(pessoa);

        PessoaPerfil vinculo = new PessoaPerfil();
        vinculo.setPessoa(pessoa);
        vinculo.setPerfil(perfil(tipo));
        pessoaPerfilRepo.save(vinculo);
        pessoa.setPerfis(new ArrayList<>(List.of(vinculo)));
        return pessoa;
    }

    private Perfil perfil(TipoPerfil tipo) {
        return perfilRepo.findByTipo(tipo).orElseThrow();
    }

    @Test
    void anonimoRecebe401NoFormatoPadrao() throws Exception {
        mvc.perform(get("/pessoa/buscar"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401))
            .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"))
            .andExpect(jsonPath("$.message").isNotEmpty())
            .andExpect(jsonPath("$.path").value("/pessoa/buscar"));
    }

    @Test
    void compradorNaoListaPessoas() throws Exception {
        mvc.perform(get("/pessoa/buscar").with(user(comprador)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void adminListaEFiltraPessoasSemExporDadosSensiveis() throws Exception {
        mvc.perform(get("/pessoa/buscar").param("termo", "tca_comp").with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].username").value("tca_comprador"))
            .andExpect(jsonPath("$[0].perfis[0]").value("COMPRADOR"))
            .andExpect(jsonPath("$[0].senha").doesNotExist())
            .andExpect(jsonPath("$[0].codigoValidacao").doesNotExist());

        mvc.perform(get("/pessoa/buscar").param("termo", "TCA_OUTRO@TESTE").with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].username").value("tca_outro"));
    }

    @Test
    void usuarioVeOsPropriosDadosMasNaoOsDeOutro() throws Exception {
        mvc.perform(get("/pessoa/buscar/id/" + comprador.getId()).with(user(comprador)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("tca_comprador"));

        mvc.perform(get("/pessoa/buscar/id/" + outro.getId()).with(user(comprador)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.codigo").value("ACESSO_NEGADO"));
    }

    @Test
    void usuarioEditaOsPropriosDadosMasNaoOsDeOutro() throws Exception {
        mvc.perform(put("/pessoa/atualizar/" + comprador.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "tca_comprador_novo", "email": "tca_novo@teste.com"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("tca_comprador_novo"))
            .andExpect(jsonPath("$.perfis[0]").value("COMPRADOR"));

        mvc.perform(put("/pessoa/atualizar/" + outro.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "invadido", "email": "invadido@teste.com"}
                    """))
            .andExpect(status().isForbidden());

        assertEquals("tca_outro",
            pessoaRepo.findById(outro.getId()).orElseThrow().getUsername());
    }

    @Test
    void adminEditaQualquerPessoa() throws Exception {
        mvc.perform(put("/pessoa/atualizar/" + outro.getId()).with(user(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "tca_outro_editado", "email": "tca_outro@teste.com"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("tca_outro_editado"));
    }

    @Test
    void edicaoComUsuarioOuEmailRepetidoRetorna409() throws Exception {
        mvc.perform(put("/pessoa/atualizar/" + comprador.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "tca_outro", "email": "tca_comprador@teste.com"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.codigo").value("CONFLITO"))
            .andExpect(jsonPath("$.message").value("Este nome de usuário já está em uso."));

        mvc.perform(put("/pessoa/atualizar/" + comprador.getId()).with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username": "tca_comprador", "email": "tca_outro@teste.com"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message").value("Este e-mail já está cadastrado."));
    }

    @Test
    void somenteAdminCriaPessoaEElaNasceComoComprador() throws Exception {
        String corpo = """
            {"username": "tca_nova", "email": "tca_nova@teste.com", "senha": "abc12345"}
            """;

        mvc.perform(post("/pessoa/registrar").contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isUnauthorized());

        mvc.perform(post("/pessoa/registrar").with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isForbidden());

        mvc.perform(post("/pessoa/registrar").with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.username").value("tca_nova"))
            .andExpect(jsonPath("$.perfis[0]").value("COMPRADOR"));
    }

    @Test
    void somenteAdminExcluiPessoa() throws Exception {
        mvc.perform(delete("/pessoa/excluir/" + outro.getId()).with(user(comprador)))
            .andExpect(status().isForbidden());

        mvc.perform(delete("/pessoa/excluir/" + outro.getId()).with(user(admin)))
            .andExpect(status().isNoContent());

        mvc.perform(get("/pessoa/buscar/id/" + outro.getId()).with(user(admin)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.codigo").value("NAO_ENCONTRADO"));
    }

    @Test
    void adminNaoExcluiAPropriaConta() throws Exception {
        mvc.perform(delete("/pessoa/excluir/" + admin.getId()).with(user(admin)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.codigo").value("REGRA_NEGOCIO"));
    }

    @Test
    void trocaDeSenhaExigeLogin() throws Exception {
        mvc.perform(put("/pessoa/trocar-senha").contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"senhaAtual": "senha123", "novaSenha": "nova1234"}
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilSomenteAdminEImpedeDuplicar() throws Exception {
        mvc.perform(get("/perfil/buscar").with(user(comprador)))
            .andExpect(status().isForbidden());

        mvc.perform(get("/perfil/buscar").with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].tipo", hasItems("ADMIN", "COMPRADOR", "VENDEDOR")));

        mvc.perform(post("/perfil/registrar").with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"tipo": "COMPRADOR"}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.codigo").value("CONFLITO"));

        mvc.perform(delete("/perfil/excluir/" + perfil(TipoPerfil.COMPRADOR).getId()).with(user(admin)))
            .andExpect(status().isConflict());
    }

    @Test
    void compradorNaoConsegueSeDarPerfilDeAdmin() throws Exception {
        String corpo = "{\"pessoaId\": " + comprador.getId()
            + ", \"perfilId\": " + perfil(TipoPerfil.ADMIN).getId() + "}";

        mvc.perform(post("/pessoa-perfil/atribuir").with(user(comprador))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isForbidden());

        mvc.perform(get("/pessoa-perfil/buscar/pessoa/" + comprador.getId()).with(user(comprador)))
            .andExpect(status().isForbidden());

        assertFalse(
            pessoaPerfilRepo.existsByPessoaIdAndPerfilId(comprador.getId(), perfil(TipoPerfil.ADMIN).getId()));
    }

    @Test
    void adminAtribuiERemovePerfilSemDuplicar() throws Exception {
        String corpo = "{\"pessoaId\": " + outro.getId()
            + ", \"perfilId\": " + perfil(TipoPerfil.VENDEDOR).getId() + "}";

        mvc.perform(post("/pessoa-perfil/atribuir").with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.tipo").value("VENDEDOR"))
            .andExpect(jsonPath("$.pessoaUsername").value("tca_outro"));

        mvc.perform(post("/pessoa-perfil/atribuir").with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
            .andExpect(status().isConflict());

        mvc.perform(get("/pessoa-perfil/buscar/pessoa/" + outro.getId()).with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));

        Long vinculoId = pessoaPerfilRepo.findByPessoaId(outro.getId()).stream()
            .filter(v -> v.getPerfil().getTipo() == TipoPerfil.VENDEDOR)
            .findFirst().orElseThrow().getId();

        mvc.perform(delete("/pessoa-perfil/remover/" + vinculoId).with(user(admin)))
            .andExpect(status().isNoContent());
    }

    @Test
    void adminNaoRemoveOProprioPerfilDeAdmin() throws Exception {
        Long vinculoId = pessoaPerfilRepo.findByPessoaId(admin.getId()).get(0).getId();

        mvc.perform(delete("/pessoa-perfil/remover/" + vinculoId).with(user(admin)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Você não pode remover o seu próprio perfil de ADMIN."));
    }

    @Test
    void validacaoRetornaCampoMensagemECodigo() throws Exception {
        mvc.perform(post("/pessoa/registrar").with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.codigo").value("VALIDACAO"))
            .andExpect(jsonPath("$.campos[*].campo", hasItems("username", "email", "senha")))
            .andExpect(jsonPath("$.campos[0].mensagem").isNotEmpty());
    }

    @Test
    void tokenDeUsuarioRenomeadoOuDesativadoNaoAutentica() throws Exception {
        String token = jwtService.gerarToken(comprador);

        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk());

        comprador.setAtivo(false);
        pessoaRepo.saveAndFlush(comprador);
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.codigo").value("NAO_AUTENTICADO"));

        comprador.setAtivo(true);
        comprador.setUsername("tca_renomeado");
        pessoaRepo.saveAndFlush(comprador);
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isUnauthorized());
    }
}
