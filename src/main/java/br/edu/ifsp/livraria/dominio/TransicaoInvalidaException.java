package br.edu.ifsp.livraria.dominio;

public class TransicaoInvalidaException extends RuntimeException {

    public TransicaoInvalidaException(StatusPedido atual, String evento) {
        super("Evento \"" + evento + "\" nao permitido para pedido no estado " + atual);
    }
}
