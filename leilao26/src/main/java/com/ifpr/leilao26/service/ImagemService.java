package com.ifpr.leilao26.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Imagem;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.ImagemRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.PessoaRepository;

@Service
public class ImagemService {
    public static final String TIPO_WEBP = "image/webp";

    @Autowired private ImagemRepository repo;
    @Autowired private LeilaoRepository leilaoRepo;
    @Autowired private PessoaRepository pessoaRepo;

    public Imagem salvarImagem(MultipartFile arquivo, Long leilaoId) throws IOException {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new RegraNegocioException("Selecione um arquivo de imagem.");
        }

        byte[] conteudo = arquivo.getBytes();
        String tipoDetectado = detectarTipoImagem(conteudo);
        if (tipoDetectado == null) {
            throw new RegraNegocioException("Formato de arquivo não suportado. Envie uma imagem JPG, PNG, GIF ou WEBP.");
        }

        Leilao leilao = leilaoRepo.findById(leilaoId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Leilão não encontrado."));

        Imagem imagem = new Imagem();
        imagem.setNomeImagem(arquivo.getOriginalFilename());
        imagem.setTipoConteudo(tipoDetectado);
        imagem.setArquivo(conteudo);
        imagem.setDataHoraCadastro(LocalDateTime.now());
        imagem.setLeilao(leilao);
        imagem.setPessoa(usuarioLogado());

        return repo.save(imagem);
    }

    public String detectarTipoImagem(byte[] conteudo) {
        if (conteudo == null) {
            return null;
        }
        if (comecaCom(conteudo, 0xFF, 0xD8, 0xFF)) {
            return MediaType.IMAGE_JPEG_VALUE;
        }
        if (comecaCom(conteudo, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        if (comecaCom(conteudo, 'G', 'I', 'F', '8')) {
            return MediaType.IMAGE_GIF_VALUE;
        }
        if (comecaCom(conteudo, 'R', 'I', 'F', 'F') && conteudo.length >= 12
                && conteudo[8] == 'W' && conteudo[9] == 'E' && conteudo[10] == 'B' && conteudo[11] == 'P') {
            return TIPO_WEBP;
        }
        return null;
    }

    private boolean comecaCom(byte[] conteudo, int... assinatura) {
        if (conteudo.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((conteudo[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    public List<Imagem> buscarPorLeilao(Long leilaoId) {
        return repo.findByLeilaoId(leilaoId);
    }

    public List<Imagem> buscarTodos() {
        return repo.findAll();
    }

    public Imagem buscarPorId(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Imagem não encontrada."));
    }

    public void excluirImagem(Long id) {
        repo.deleteById(id);
    }
    
    private Pessoa usuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        return pessoaRepo.findByUsername(auth.getName());
    }
}
