package br.ueg.sgo.exception;

import br.ueg.sgo.exception.AcessoNegadoException;
import br.ueg.sgo.exception.NaoEncontradoException;
import br.ueg.sgo.exception.RegraNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private ResponseEntity<Map<String, Object>> corpo(HttpStatus status, String mensagem) {
        return corpo(status, mensagem, Map.of());
    }

    private ResponseEntity<Map<String, Object>> corpo(HttpStatus status, String mensagem,
                                                      Map<String, String> campos) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("mensagem", mensagem);
        if (campos != null && !campos.isEmpty()) {
            body.put("campos", campos);
        }
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, Object>> regraNegocio(RegraNegocioException e) {
        return corpo(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<Map<String, Object>> acessoNegado(AcessoNegadoException e) {
        return corpo(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(NaoEncontradoException e) {
        return corpo(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> duplicidade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade: {}", e.getMostSpecificCause().getMessage());
        return corpo(HttpStatus.CONFLICT,
                "registro duplicado ou vinculado a outro cadastro; verifique CPF, CNPJ, e-mail e demais campos únicos");
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Map<String, Object>> validacao(Exception e) {
        var resultado = e instanceof MethodArgumentNotValidException validacao
                ? validacao.getBindingResult()
                : ((BindException) e).getBindingResult();
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError erro : resultado.getFieldErrors()) {
            campos.put(erro.getField(), erro.getDefaultMessage());
        }
        return corpo(HttpStatus.BAD_REQUEST, "há campos inválidos", campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> corpoInvalido(HttpMessageNotReadableException e) {
        return corpo(HttpStatus.BAD_REQUEST, "dados enviados em formato inválido");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> parametroAusente(MissingServletRequestParameterException e) {
        return corpo(HttpStatus.BAD_REQUEST, "parâmetro obrigatório ausente: " + e.getParameterName(),
                Map.of(e.getParameterName(), "informe este campo"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tipoInvalido(MethodArgumentTypeMismatchException e) {
        return corpo(HttpStatus.BAD_REQUEST, "valor inválido para o campo " + e.getName(),
                Map.of(e.getName(), "valor inválido"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> recursoNaoEncontrado(NoResourceFoundException e) {
        return corpo(HttpStatus.NOT_FOUND, "recurso não encontrado");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> metodoNaoPermitido(HttpRequestMethodNotSupportedException e) {
        return corpo(HttpStatus.METHOD_NOT_ALLOWED, "método HTTP não permitido para este recurso");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> arquivoGrande(MaxUploadSizeExceededException e) {
        return corpo(HttpStatus.PAYLOAD_TOO_LARGE, "o arquivo enviado excede o limite permitido");
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, Object>> parteAusente(MissingServletRequestPartException e) {
        return corpo(HttpStatus.BAD_REQUEST, "arquivo obrigatório não enviado",
                Map.of(e.getRequestPartName(), "selecione um arquivo"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception e) {
        log.error("Erro inesperado", e);
        return corpo(HttpStatus.INTERNAL_SERVER_ERROR, "erro interno ao processar a solicitação");
    }
}
