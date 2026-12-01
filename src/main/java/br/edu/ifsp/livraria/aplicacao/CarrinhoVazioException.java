package br.edu.ifsp.livraria.aplicacao;

public class CarrinhoVazioException extends RuntimeException {

    public CarrinhoVazioException() {
        super("Nao foi possivel prosseguir com o pedido: o carrinho esta vazio");
    }
}
