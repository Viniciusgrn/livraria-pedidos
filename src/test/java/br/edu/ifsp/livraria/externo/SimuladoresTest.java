package br.edu.ifsp.livraria.externo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.edu.ifsp.livraria.aplicacao.CepInvalidoException;
import br.edu.ifsp.livraria.dominio.Regiao;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Simuladores dos sistemas externos")
class SimuladoresTest {

    private final SistemaFreteSimulado frete = new SistemaFreteSimulado();
    private final SistemaCartaoSimulado cartao = new SistemaCartaoSimulado();
    private final SistemaBancoSimulado banco = new SistemaBancoSimulado();

    @ParameterizedTest(name = "CEP {0} => {1}")
    @CsvSource({
            "12900-000, SUDESTE",
            "69000-000, OUTRAS",
            "12900000,  SUDESTE",
            "01000-000, SUDESTE",
            "39999-999, SUDESTE",
            "40000-000, OUTRAS",
            "99999-999, OUTRAS"
    })
    void deveIdentificarRegiaoPeloCep(String cep, Regiao esperada) {
        assertThat(frete.consultarRegiao(cep)).isEqualTo(esperada);
        assertThat(esperada.getPercentualFrete()).isPositive();
    }

    @ParameterizedTest(name = "CEP invalido: \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "00999-999", "1290-000", "129000-000", "ABCDE-FGH"})
    void deveRejeitarCepInvalido(String cep) {
        assertThatThrownBy(() -> frete.consultarRegiao(cep)).isInstanceOf(CepInvalidoException.class);
    }

    @Test
    void percentuaisDeFreteDaRn02() {
        assertThat(Regiao.SUDESTE.getPercentualFrete()).isEqualByComparingTo("0.05");
        assertThat(Regiao.OUTRAS.getPercentualFrete()).isEqualByComparingTo("0.10");
    }

    @Test
    void cartaoSimuladoRecusaNumerosTerminadosEm0000() {
        assertThat(cartao.autorizar("4111111111111111", BigDecimal.TEN)).isTrue();
        assertThat(cartao.autorizar("4111111111110000", BigDecimal.TEN)).isFalse();
        assertThat(cartao.autorizar(null, BigDecimal.TEN)).isFalse();
        assertThatCode(() -> cartao.estornar(1L, BigDecimal.TEN)).doesNotThrowAnyException();
    }

    @Test
    void bancoSimuladoRecusaChavesIniciadasPorRecusa() {
        assertThat(banco.autorizarPix("cliente@email.com", BigDecimal.TEN)).isTrue();
        assertThat(banco.autorizarPix("recusa@email.com", BigDecimal.TEN)).isFalse();
        assertThat(banco.autorizarPix(null, BigDecimal.TEN)).isFalse();
        assertThatCode(() -> banco.devolverPix(1L, BigDecimal.TEN)).doesNotThrowAnyException();
    }
}
