package br.edu.ifsp.livraria.externo;

import br.edu.ifsp.livraria.aplicacao.SistemaCartao;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SistemaCartaoSimulado implements SistemaCartao {

    @Override
    public boolean autorizar(String numeroCartao, BigDecimal valor) {
        return numeroCartao != null && !numeroCartao.endsWith("0000");
    }

    @Override
    public void estornar(Long pedidoId, BigDecimal valor) {
        System.out.println("[Sistema de Cartao] Estorno de R$ " + valor + " referente ao pedido " + pedidoId);
    }
}
