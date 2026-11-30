package br.com.nviva.util;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Transforma os erros em respostas JSON no formato {"error": "mensagem"}, que o site mostra na tela. */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> erroDaApi(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> arquivoGrande(MaxUploadSizeExceededException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "A imagem deve ter no máximo 5 MB."));
    }

    @ExceptionHandler({ MultipartException.class, HttpMessageNotReadableException.class })
    public ResponseEntity<Map<String, Object>> pedidoInvalido(Exception e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Dados enviados inválidos."));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(NoResourceFoundException e) {
        return ResponseEntity.status(404).body(Map.of("error", "Página não encontrada."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> erroGeral(Exception e) {
        if (e instanceof ErrorResponse respostaSpring) {
            // Erros comuns do Spring (método errado, parâmetro faltando...) mantêm o código HTTP original
            return ResponseEntity.status(respostaSpring.getStatusCode()).body(Map.of("error", "Requisição inválida."));
        }
        LOG.error("Erro inesperado", e);
        return ResponseEntity.status(500).body(Map.of("error", "Ocorreu um erro."));
    }
}
