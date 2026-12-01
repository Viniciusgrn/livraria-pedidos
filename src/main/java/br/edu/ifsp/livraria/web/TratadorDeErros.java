package br.edu.ifsp.livraria.web;

import br.edu.ifsp.livraria.aplicacao.CarrinhoVazioException;
import br.edu.ifsp.livraria.aplicacao.CepInvalidoException;
import br.edu.ifsp.livraria.aplicacao.ClienteNaoEncontradoException;
import br.edu.ifsp.livraria.aplicacao.PagamentoInvalidoException;
import br.edu.ifsp.livraria.aplicacao.PedidoNaoEncontradoException;
import br.edu.ifsp.livraria.dominio.TransicaoInvalidaException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratadorDeErros {

    @ExceptionHandler({CarrinhoVazioException.class, CepInvalidoException.class, PagamentoInvalidoException.class,
            IllegalArgumentException.class})
    public ResponseEntity<Map<String, String>> requisicaoInvalida(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(Map.of("erro", e.getMessage()));
    }

    @ExceptionHandler({ClienteNaoEncontradoException.class, PedidoNaoEncontradoException.class})
    public ResponseEntity<Map<String, String>> naoEncontrado(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("erro", e.getMessage()));
    }

    @ExceptionHandler(TransicaoInvalidaException.class)
    public ResponseEntity<Map<String, String>> conflito(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("erro", e.getMessage()));
    }
}
