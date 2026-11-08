package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.service.Pagina;
import br.ueg.sgo.service.Paginacao;
import br.ueg.sgo.model.Perfil;
import br.ueg.sgo.service.AcessoService;
import br.ueg.sgo.service.RelatorioService;
import br.ueg.sgo.model.Permissao;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final AcessoService acesso;
    private final RelatorioService relatorios;

    public UsuarioController(AcessoService acesso, RelatorioService relatorios) {
        this.acesso = acesso;
        this.relatorios = relatorios;
    }

    public record UsuarioRequest(String nome, String email, Perfil perfil, Set<Long> obras,
                                 Set<Permissao> permissoes) {
    }

    @GetMapping
    public List<AcessoService.UsuarioView> usuarios(Sessao sessao,
                                                     @RequestParam(required = false) Long obraId,
                                                     @RequestParam(required = false) Integer pagina,
                                                     @RequestParam(required = false) Integer tamanho,
                                                     HttpServletResponse response) {
        Pagina<AcessoService.UsuarioView> resultado = Paginacao.paginar(
                acesso.listar(sessao, obraId), pagina, tamanho);
        Paginacao.cabecalhos(response, resultado);
        return resultado.itens();
    }

    @GetMapping("/pdf")
    public ResponseEntity<byte[]> usuariosPdf(Sessao sessao,
                                              @RequestParam(required = false) Long obraId) {
        List<AcessoService.UsuarioView> lista = acesso.listar(sessao, obraId);
        byte[] pdf = relatorios.usuarios(lista, sessao.nome());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"usuarios.pdf\"")
                .body(pdf);
    }

    @PostMapping
    public String criarUsuario(Sessao sessao,
                               @RequestBody UsuarioRequest req) {
        return acesso.criarUsuario(sessao, req.nome(), req.email(), req.perfil(), req.obras(),
                req.permissoes());
    }

    @PutMapping("/{id}")
    public AcessoService.UsuarioView atualizarUsuario(Sessao sessao, @PathVariable Long id,
                                                      @RequestBody UsuarioRequest req) {
        return acesso.atualizarUsuario(sessao, id, req.nome(), req.email(), req.perfil(), req.obras(),
                req.permissoes());
    }

    @PostMapping("/{id}/redefinir-senha")
    public String redefinirSenha(Sessao sessao, @PathVariable Long id) {
        return acesso.redefinirSenha(sessao, id);
    }

    @PatchMapping("/{id}/desativar")
    public void desativarUsuario(Sessao sessao, @PathVariable Long id) {
        acesso.desativar(sessao, id);
    }

    @PatchMapping("/{id}/reativar")
    public void reativarUsuario(Sessao sessao, @PathVariable Long id) {
        acesso.reativar(sessao, id);
    }

    @DeleteMapping("/{id}")
    public void excluirUsuario(Sessao sessao, @PathVariable Long id) {
        acesso.excluirUsuario(sessao, id);
    }
}
