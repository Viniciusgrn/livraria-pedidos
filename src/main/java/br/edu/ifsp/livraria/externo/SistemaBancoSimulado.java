package br.edu.ifsp.livraria.externo;

import br.edu.ifsp.livraria.aplicacao.SistemaBanco;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SistemaBancoSimulado implements SistemaBanco {

    @Override
    public boolean autorizarPix(String chavePix, BigDecimal valor) {
        return chavePix != null && !chavePix.toLowerCase().startsWith("recusa");
    }

    @Override
    public void devolverPix(Long pedidoId, BigDecimal valor) {
        System.out.println("[Sistema de Banco] Devolucao Pix de R$ " + valor + " referente ao pedido " + pedidoId);
    }
}
