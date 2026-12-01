package br.edu.ifsp.livraria.aplicacao;

public class ClienteNaoEncontradoException extends RuntimeException {

    public ClienteNaoEncontradoException(Long clienteId) {
        super("Cliente nao encontrado ou nao autenticado: " + clienteId);
    }
}
