package br.edu.ifsp.livraria.aplicacao;

public class PagamentoInvalidoException extends RuntimeException {

    public PagamentoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
