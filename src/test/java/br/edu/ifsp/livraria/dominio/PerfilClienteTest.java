package br.edu.ifsp.livraria.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("RN01 - Perfil do cliente por tempo de vinculo")
class PerfilClienteTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 20);

    @ParameterizedTest(name = "cadastro em {0} => {1} ({2})")
    @CsvSource({
            "2026-05-20, SEM_PERFIL, 6 meses de vinculo",
            "2024-11-20, BRONZE,     2 anos de vinculo",
            "2022-11-20, PRATA,      4 anos de vinculo",
            "2018-11-20, OURO,       8 anos de vinculo",
            "2026-11-20, SEM_PERFIL, cadastro hoje (limite inferior do dominio)",
            "2025-11-21, SEM_PERFIL, 1 ano menos 1 dia",
            "2025-11-20, BRONZE,     exatamente 1 ano",
            "2023-11-21, BRONZE,     3 anos menos 1 dia",
            "2023-11-20, PRATA,      exatamente 3 anos",
            "2021-11-20, PRATA,      exatamente 5 anos",
            "2021-11-19, OURO,       5 anos e 1 dia"
    })
    void deveIdentificarPerfilPeloTempoDeVinculo(LocalDate cadastro, PerfilCliente esperado, String descricao) {
        assertThat(PerfilCliente.porVinculo(cadastro, HOJE)).as(descricao).isEqualTo(esperado);
    }

    @Test
    @DisplayName("classe invalida: data de cadastro futura")
    void deveRejeitarDataDeCadastroFutura() {
        assertThatThrownBy(() -> PerfilCliente.porVinculo(HOJE.plusDays(1), HOJE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("futura");
    }

    @Test
    @DisplayName("classe invalida: datas nao informadas")
    void deveRejeitarDatasNulas() {
        assertThatThrownBy(() -> PerfilCliente.porVinculo(null, HOJE)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PerfilCliente.porVinculo(HOJE, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("percentuais de desconto: 0%, 3%, 5% e 10%")
    void devePossuirOsPercentuaisDaRegra() {
        assertThat(PerfilCliente.SEM_PERFIL.getPercentualDesconto()).isEqualByComparingTo("0.00");
        assertThat(PerfilCliente.BRONZE.getPercentualDesconto()).isEqualByComparingTo("0.03");
        assertThat(PerfilCliente.PRATA.getPercentualDesconto()).isEqualByComparingTo("0.05");
        assertThat(PerfilCliente.OURO.getPercentualDesconto()).isEqualByComparingTo("0.10");
    }
}
