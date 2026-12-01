package br.edu.ifsp.livraria.aplicacao;

public class PedidoNaoEncontradoException extends RuntimeException {

    public PedidoNaoEncontradoException(Long pedidoId) {
        super("Pedido nao encontrado: " + pedidoId);
    }
}
