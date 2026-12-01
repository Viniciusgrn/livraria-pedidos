package br.edu.ifsp.livraria.aplicacao;

import br.edu.ifsp.livraria.dominio.FormaPagamento;

public record DadosPagamento(FormaPagamento forma, String numeroCartao, String chavePix) {

    public static DadosPagamento cartao(String numeroCartao) {
        return new DadosPagamento(FormaPagamento.CARTAO_CREDITO, numeroCartao, null);
    }

    public static DadosPagamento pix(String chavePix) {
        return new DadosPagamento(FormaPagamento.PIX, null, chavePix);
    }

    public void validar() {
        if (forma == null) {
            throw new PagamentoInvalidoException("Forma de pagamento deve ser cartao de credito ou Pix");
        }
        if (forma == FormaPagamento.CARTAO_CREDITO) {
            if (numeroCartao == null || !numeroCartao.matches("\\d{16}")) {
                throw new PagamentoInvalidoException("Numero do cartao deve ter exatamente 16 digitos");
            }
        } else {
            if (chavePix == null || chavePix.isBlank()) {
                throw new PagamentoInvalidoException("Chave Pix e obrigatoria");
            }
        }
    }
}
