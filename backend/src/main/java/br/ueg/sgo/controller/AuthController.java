package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.model.Perfil;
import br.ueg.sgo.model.Permissao;
import br.ueg.sgo.service.AcessoService;
import br.ueg.sgo.service.AutenticacaoService;
import br.ueg.sgo.exception.NaoEncontradoException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Set;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AcessoService acesso;
    private final AutenticacaoService autenticacao;
    private final String cookieSessao;
    private final String cookieCsrf;
    private final boolean cookieSeguro;

    public AuthController(AcessoService acesso,
                          AutenticacaoService autenticacao,
                          @Value("${sgo.seguranca.cookie-sessao:SGO_SESSAO}") String cookieSessao,
                          @Value("${sgo.seguranca.cookie-csrf:SGO_CSRF}") String cookieCsrf,
                          @Value("${sgo.seguranca.cookie-secure:false}") boolean cookieSeguro) {
        this.acesso = acesso;
        this.autenticacao = autenticacao;
        this.cookieSessao = cookieSessao;
        this.cookieCsrf = cookieCsrf;
        this.cookieSeguro = cookieSeguro;
    }

    public record LoginRequest(String email, String senha) {
    }

    public record SessaoResponse(long usuarioId, String nome, Perfil perfil, Set<Long> obras,
                                 Set<Permissao> permissoes, Long obraAtual,
                                 boolean deveTrocarSenha) {
        static SessaoResponse de(Sessao s) {
            return new SessaoResponse(s.usuarioId(), s.nome(), s.perfil(), s.obras(),
                    s.permissoes(), s.obraAtual(), s.deveTrocarSenha());
        }
    }

    public record TrocaSenhaRequest(String senhaAtual, String novaSenha, String confirmacao) {
    }

    public record ObraRequest(Long obraId) {
    }

    @PostMapping("/login")
    public SessaoResponse login(@RequestBody LoginRequest req,
                                HttpServletResponse response) {
        Sessao sessao = acesso.login(req.email(), req.senha());
        AutenticacaoService.RegistroSessao registro = autenticacao.abrir(sessao);

        Duration validade = Duration.between(LocalDateTime.now(), registro.expiraEm());
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie
                .from(cookieSessao, registro.token())
                .httpOnly(true)
                .secure(cookieSeguro)
                .sameSite("Lax")
                .path("/")
                .maxAge(validade)
                .build().toString());
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie
                .from(cookieCsrf, registro.csrfToken())
                .httpOnly(false)
                .secure(cookieSeguro)
                .sameSite("Lax")
                .path("/")
                .maxAge(validade)
                .build().toString());

        return SessaoResponse.de(sessao);
    }

    @GetMapping("/eu")
    public SessaoResponse eu(Sessao sessao) {
        return SessaoResponse.de(sessao);
    }

    @PostMapping("/obra")
    public SessaoResponse selecionarObra(Sessao sessao, @RequestBody ObraRequest req,
                                         HttpServletRequest request) {
        if (req.obraId() == null || !acesso.existeObra(req.obraId())) {
            throw new NaoEncontradoException("obra não encontrada");
        }
        Sessao atualizada = autenticacao.definirObra(lerCookie(request, cookieSessao), req.obraId());
        return SessaoResponse.de(atualizada);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) {
        autenticacao.encerrar(lerCookie(request, cookieSessao));
        limparCookie(response, cookieSessao);
        limparCookie(response, cookieCsrf);
    }

    @PostMapping("/trocar-senha")
    public void trocarSenha(Sessao sessao, @RequestBody TrocaSenhaRequest req) {
        acesso.trocarSenha(sessao.usuarioId(), req.senhaAtual(), req.novaSenha(), req.confirmacao());
    }

    private String lerCookie(HttpServletRequest request, String nome) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (nome.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void limparCookie(HttpServletResponse response, String nome) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie
                .from(nome, "")
                .httpOnly(true)
                .secure(cookieSeguro)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build().toString());
    }
}
