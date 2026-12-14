package com.barberconnect.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.Nullable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Converte exceções em respostas RFC 9457 (arquitetura.md §5). Nunca devolve stack trace:
 * erros inesperados geram 500 com mensagem genérica e o detalhe vai apenas para o log.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String CAMPOS_INVALIDOS = "Um ou mais campos estão inválidos.";

    /** Restrições do banco traduzidas em mensagens de negócio (409). */
    private static final Map<String, String> RESTRICOES = Map.of(
            "uk_agend_slot", "Este horário acabou de ser reservado. Escolha outro.",
            "uk_usuarios_email", "Este e-mail já está cadastrado.",
            "uk_servicos_barbearia_nome", "Já existe um serviço com este nome nesta barbearia.",
            "uk_horarios_barbearia_dia", "Já existe horário de funcionamento para este dia da semana.",
            "uk_barbeiros_usuario_barbearia", "Este usuário já é barbeiro nesta barbearia.");

    private final Problemas problemas;

    public GlobalExceptionHandler(Problemas problemas) {
        this.problemas = problemas;
    }

    // ------------------------------------------------------------------ domínio

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApi(ApiException ex, HttpServletRequest request) {
        ProblemDetail problema = problemas.criar(ex.getStatus(), ex.getTitulo(), ex.getMessage(), request.getRequestURI());
        ex.getPropriedades().forEach(problema::setProperty);
        ResponseEntity.BodyBuilder resposta = ResponseEntity.status(ex.getStatus());
        if (ex instanceof MuitasTentativasException muitas) {
            resposta.header(HttpHeaders.RETRY_AFTER, String.valueOf(muitas.getSegundosParaNovaTentativa()));
        }
        return resposta.body(problema);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegridade(DataIntegrityViolationException ex, HttpServletRequest request) {
        String mensagem = String.valueOf(ex.getMostSpecificCause().getMessage());
        String minuscula = mensagem.toLowerCase();
        for (Map.Entry<String, String> restricao : RESTRICOES.entrySet()) {
            if (minuscula.contains(restricao.getKey())) {
                return problema(HttpStatus.CONFLICT, restricao.getValue(), request);
            }
        }
        if (minuscula.contains("check constraint")) {
            log.warn("Restrição CHECK violada (validação ausente na API): {}", mensagem);
            return problema(HttpStatus.BAD_REQUEST, CAMPOS_INVALIDOS, request);
        }
        log.warn("Violação de integridade: {}", mensagem);
        return problema(HttpStatus.CONFLICT, "A operação viola uma restrição de integridade dos dados.", request);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleVersao(ObjectOptimisticLockingFailureException ex, HttpServletRequest request) {
        return problema(HttpStatus.CONFLICT,
                "O registro foi alterado por outra operação ao mesmo tempo. Atualize a página e tente novamente.", request);
    }

    @ExceptionHandler({PessimisticLockingFailureException.class, CannotAcquireLockException.class,
            QueryTimeoutException.class, jakarta.persistence.LockTimeoutException.class,
            jakarta.persistence.PessimisticLockException.class})
    public ResponseEntity<ProblemDetail> handleLock(Exception ex, HttpServletRequest request) {
        return problema(HttpStatus.CONFLICT, "Agenda ocupada no momento, tente novamente.", request);
    }

    /** Deixa o Spring Security decidir entre 401 (anônimo) e 403 (autenticado). */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void repassarSeguranca(RuntimeException ex) {
        throw ex;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleInesperado(Exception ex, HttpServletRequest request) {
        log.error("Erro inesperado em {} {}", request.getMethod(), request.getRequestURI(), ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado. Tente novamente em instantes.", request);
    }

    // ------------------------------------------------------------------ validação e protocolo

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> campos = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(erro -> campos.add(campo(erro.getField(), erro.getDefaultMessage())));
        ex.getBindingResult().getGlobalErrors().forEach(erro -> campos.add(campo(erro.getObjectName(), erro.getDefaultMessage())));
        return validacao(campos, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers, HttpStatusCode status,
                                                                            WebRequest request) {
        List<Map<String, String>> campos = new ArrayList<>();
        ex.getParameterValidationResults().forEach(resultado -> {
            String nome = resultado.getMethodParameter().getParameterName();
            for (MessageSourceResolvable erro : resultado.getResolvableErrors()) {
                String campo = erro instanceof FieldError fieldError ? fieldError.getField() : nome;
                campos.add(campo(campo, erro.getDefaultMessage()));
            }
        });
        return validacao(campos, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        if (ex.getCause() instanceof MismatchedInputException entrada && !entrada.getPath().isEmpty()) {
            String campo = entrada.getPath().stream()
                    .map(r -> r.getFieldName() != null ? r.getFieldName() : "[" + r.getIndex() + "]")
                    .collect(Collectors.joining("."));
            String mensagem = entrada instanceof InvalidFormatException ? "valor em formato inválido" : "valor inválido";
            return validacao(List.of(campo(campo, mensagem)), request);
        }
        ProblemDetail problema = problemas.criar(HttpStatus.BAD_REQUEST, null,
                "O corpo da requisição está ausente ou malformado.", caminho(request));
        return ResponseEntity.badRequest().body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        ProblemDetail problema = body instanceof ProblemDetail existente ? existente
                : ProblemDetail.forStatus(statusCode);
        problema.setTitle(Problemas.tituloPadrao(statusCode));
        String detalhe = detalheEmPortugues(ex);
        if (detalhe != null) {
            problema.setDetail(detalhe);
        }
        problemas.completar(problema, caminho(request));
        return super.handleExceptionInternal(ex, problema, headers, statusCode, request);
    }

    // ------------------------------------------------------------------ apoio

    private String detalheEmPortugues(Exception ex) {
        if (ex instanceof MissingServletRequestParameterException faltando) {
            return "O parâmetro obrigatório '" + faltando.getParameterName() + "' não foi informado.";
        }
        if (ex instanceof MissingServletRequestPartException faltando) {
            return "A parte obrigatória '" + faltando.getRequestPartName() + "' não foi enviada.";
        }
        if (ex instanceof TypeMismatchException tipo) {
            return "O parâmetro '" + tipo.getPropertyName() + "' tem um valor inválido.";
        }
        if (ex instanceof HttpRequestMethodNotSupportedException) {
            return "Método HTTP não suportado nesta rota.";
        }
        if (ex instanceof HttpMediaTypeNotSupportedException) {
            return "Tipo de conteúdo não suportado.";
        }
        if (ex instanceof MaxUploadSizeExceededException) {
            return "O arquivo excede o tamanho máximo permitido (2 MB).";
        }
        if (ex instanceof NoResourceFoundException) {
            return "Recurso não encontrado.";
        }
        return null;
    }

    private ResponseEntity<Object> validacao(List<Map<String, String>> campos, WebRequest request) {
        ProblemDetail problema = problemas.criar(HttpStatus.BAD_REQUEST, "Dados inválidos", CAMPOS_INVALIDOS, caminho(request));
        problema.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(problema);
    }

    private ResponseEntity<ProblemDetail> problema(HttpStatus status, String detalhe, HttpServletRequest request) {
        return ResponseEntity.status(status).body(problemas.criar(status, null, detalhe, request.getRequestURI()));
    }

    private static Map<String, String> campo(String campo, String mensagem) {
        Map<String, String> item = new LinkedHashMap<>();
        item.put("campo", campo);
        item.put("mensagem", mensagem);
        return item;
    }

    private static String caminho(WebRequest request) {
        return request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : null;
    }
}
