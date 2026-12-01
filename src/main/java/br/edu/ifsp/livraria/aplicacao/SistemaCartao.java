package br.edu.ifsp.livraria.aplicacao;

import java.math.BigDecimal;

public interface SistemaCartao {

    boolean autorizar(String numeroCartao, BigDecimal valor);

    void estornar(Long pedidoId, BigDecimal valor);
}
