package br.edu.ifsp.livraria.dominio;

import java.math.BigDecimal;
import java.time.LocalDate;

public enum PerfilCliente {

    SEM_PERFIL("0.00"),
    BRONZE("0.03"),
    PRATA("0.05"),
    OURO("0.10");

    private final BigDecimal percentualDesconto;

    PerfilCliente(String percentualDesconto) {
        this.percentualDesconto = new BigDecimal(percentualDesconto);
    }

    public BigDecimal getPercentualDesconto() {
        return percentualDesconto;
    }

    public static PerfilCliente porVinculo(LocalDate dataCadastro, LocalDate hoje) {
        if (dataCadastro == null || hoje == null) {
            throw new IllegalArgumentException("Datas de cadastro e de referencia sao obrigatorias");
        }
        if (dataCadastro.isAfter(hoje)) {
            throw new IllegalArgumentException("Data de cadastro nao pode ser futura");
        }
        if (hoje.isBefore(dataCadastro.plusYears(1))) {
            return SEM_PERFIL;
        }
        if (hoje.isBefore(dataCadastro.plusYears(3))) {
            return BRONZE;
        }
        if (!hoje.isAfter(dataCadastro.plusYears(5))) {
            return PRATA;
        }
        return OURO;
    }
}
