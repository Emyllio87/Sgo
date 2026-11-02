package br.ueg.sgo.controller;

import br.ueg.sgo.config.Sessao;
import br.ueg.sgo.service.BackupService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Página de configuração: exportação para download (dados + anexos) e
 * importação/restauração completa. Todas as operações exigem perfil ADMIN.
 */
@RestController
@RequestMapping("/api/configuracao")
public class ConfiguracaoController {

    private static final MediaType ZIP = new MediaType("application", "zip");
    private static final DateTimeFormatter NOME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final BackupService backup;

    public ConfiguracaoController(BackupService backup) {
        this.backup = backup;
    }

    /** Exporta todos os dados e todos os anexos em um único zip para download. */
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportarTudo(Sessao sessao) {
        BackupService.Pacote pacote = backup.exportarTudo(sessao);
        return arquivo(pacote.zip(), ZIP, "sgo-backup-" + LocalDateTime.now().format(NOME) + ".zip");
    }

    /** Exporta somente os dados, sem os arquivos de anexo. */
    @GetMapping("/exportar.json")
    public ResponseEntity<byte[]> exportarDados(Sessao sessao) {
        return arquivo(backup.exportarDados(sessao), MediaType.APPLICATION_JSON,
                "sgo-dados-" + LocalDateTime.now().format(NOME) + ".json");
    }

    @PostMapping("/importar")
    public BackupService.ImportacaoResultado importar(Sessao sessao,
                                                     @RequestParam("arquivo") MultipartFile arquivo) {
        return backup.importar(sessao, arquivo);
    }

    private ResponseEntity<byte[]> arquivo(byte[] conteudo, MediaType tipo, String nome) {
        ContentDisposition disposicao = ContentDisposition.attachment()
                .filename(nome, StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicao.toString())
                .body(conteudo);
    }
}
