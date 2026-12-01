package br.edu.ifsp.livraria.aplicacao;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.ifsp.livraria.dominio.FormaPagamento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("RN03 - Dados de pagamento")
class DadosPagamentoTest {

    @Test
    @DisplayName("classe valida: cartao com 16 digitos")
    void deveAceitarCartaoCom16Digitos() {
        assertThatCode(() -> DadosPagamento.cartao("4111111111111111").validar()).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("classe valida: Pix com chave informada")
    void deveAceitarPixComChave() {
        assertThatCode(() -> DadosPagamento.pix("cliente@email.com").validar()).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "cartao invalido: \"{0}\"")
    @NullSource
    @ValueSource(strings = {
            "",
            "411111111111111",
            "41111111111111111",
            "4111-1111-1111-1111",
            "4111aaaa11111111"
    })
    void deveRejeitarNumeroDeCartaoInvalido(String numero) {
        assertThatThrownBy(() -> DadosPagamento.cartao(numero).validar())
                .isInstanceOf(PagamentoInvalidoException.class)
                .hasMessageContaining("16 digitos");
    }

    @ParameterizedTest(name = "chave Pix invalida: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "   "})
    void deveRejeitarChavePixVazia(String chave) {
        assertThatThrownBy(() -> DadosPagamento.pix(chave).validar())
                .isInstanceOf(PagamentoInvalidoException.class)
                .hasMessageContaining("Chave Pix");
    }

    @Test
    @DisplayName("classe invalida: forma de pagamento diferente de cartao e Pix")
    void deveRejeitarFormaDePagamentoNaoInformada() {
        assertThatThrownBy(() -> new DadosPagamento(null, "4111111111111111", null).validar())
                .isInstanceOf(PagamentoInvalidoException.class)
                .hasMessageContaining("cartao de credito ou Pix");
    }

    @Test
    void fabricasDevemDefinirAForma() {
        org.assertj.core.api.Assertions.assertThat(DadosPagamento.cartao("1").forma())
                .isEqualTo(FormaPagamento.CARTAO_CREDITO);
        org.assertj.core.api.Assertions.assertThat(DadosPagamento.pix("x").forma()).isEqualTo(FormaPagamento.PIX);
    }
}
