package br.edu.ifsp.livraria.aplicacao;

import br.edu.ifsp.livraria.dominio.PerfilCliente;
import br.edu.ifsp.livraria.dominio.Regiao;
import java.math.BigDecimal;

public record ResumoPedido(PerfilCliente perfil, Regiao regiao, BigDecimal subtotal, BigDecimal desconto,
                           BigDecimal frete, BigDecimal total) {
}
