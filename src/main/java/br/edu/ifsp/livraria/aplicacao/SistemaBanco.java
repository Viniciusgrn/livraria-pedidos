package br.edu.ifsp.livraria.aplicacao;

import java.math.BigDecimal;

public interface SistemaBanco {

    boolean autorizarPix(String chavePix, BigDecimal valor);

    void devolverPix(Long pedidoId, BigDecimal valor);
}
