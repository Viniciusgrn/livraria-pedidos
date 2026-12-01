package br.edu.ifsp.livraria.dominio;

import java.math.BigDecimal;

public enum Regiao {

    SUDESTE("0.05"),
    OUTRAS("0.10");

    private final BigDecimal percentualFrete;

    Regiao(String percentualFrete) {
        this.percentualFrete = new BigDecimal(percentualFrete);
    }

    public BigDecimal getPercentualFrete() {
        return percentualFrete;
    }
}
