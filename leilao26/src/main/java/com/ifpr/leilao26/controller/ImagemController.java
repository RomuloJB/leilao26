package com.ifpr.leilao26.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ifpr.leilao26.dto.ImagemResponseDTO;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.model.Imagem;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.ImagemService;
import com.ifpr.leilao26.service.LeilaoService;

@RestController
@CrossOrigin
@RequestMapping("/imagem")
public class ImagemController {
    private static final String POLITICA_SEM_SCRIPT = "default-src 'none'; sandbox";

    @Autowired private ImagemService serv;
    @Autowired private LeilaoService leilaoServ;

    @PostMapping("/upload")
    public ResponseEntity<ImagemResponseDTO> upload(@RequestParam("arquivo") MultipartFile arquivo,
                                                    @RequestParam("leilaoId") Long leilaoId,
                                                    @AuthenticationPrincipal Pessoa pessoaLogada) throws IOException {
        verificarPermissao(leilaoServ.buscarPorId(leilaoId), pessoaLogada);

        Imagem salva = serv.salvarImagem(arquivo, leilaoId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ImagemResponseDTO.from(salva));
    }

    @GetMapping("/arquivo/{id}")
    public ResponseEntity<byte[]> baixarArquivo(@PathVariable Long id) {
        Imagem imagem = serv.buscarPorId(id);
        if (imagem.getArquivo() == null) {
            throw new RecursoNaoEncontradoException("Arquivo da imagem não encontrado.");
        }

        String tipoDetectado = serv.detectarTipoImagem(imagem.getArquivo());
        boolean ehImagem = tipoDetectado != null;

        MediaType tipo = ehImagem ? MediaType.parseMediaType(tipoDetectado) : MediaType.APPLICATION_OCTET_STREAM;
        ContentDisposition disposicao = ehImagem
            ? ContentDisposition.inline().build()
            : ContentDisposition.attachment().filename("arquivo").build();

        return ResponseEntity.ok()
            .contentType(tipo)
            .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
            .header("Content-Security-Policy", POLITICA_SEM_SCRIPT)
            .header("X-Content-Type-Options", "nosniff")
            .body(imagem.getArquivo());
    }

    @GetMapping("/buscar")
    public List<ImagemResponseDTO> buscarTodos(){
        return serv.buscarTodos().stream().map(ImagemResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public ImagemResponseDTO buscarPorId(@PathVariable("id") Long id){
        return ImagemResponseDTO.from(serv.buscarPorId(id));
    }

    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<Void> excluirImagem(@PathVariable("id") Long id,
                                              @AuthenticationPrincipal Pessoa pessoaLogada){
        Imagem imagem = serv.buscarPorId(id);
        verificarPermissao(imagem.getLeilao(), pessoaLogada);
        serv.excluirImagem(id);
        return ResponseEntity.noContent().build();
    }

    private void verificarPermissao(Leilao leilao, Pessoa pessoaLogada) {
        boolean isDono = leilao.getVendedor() != null
            && leilao.getVendedor().getId().equals(pessoaLogada.getId());
        boolean isAdmin = pessoaLogada.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isDono && !isAdmin) {
            throw new AccessDeniedException("Você não tem permissão para alterar as imagens deste leilão.");
        }
    }
}
