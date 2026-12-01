package br.edu.ifsp.livraria.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Entidades de dominio")
class EntidadesTest {

    private final Livro sommerville = new Livro("Engenharia de Software", "Sommerville", new BigDecimal("100.00"));
    private final Livro delamaro = new Livro("Introducao ao Teste de Software", "Delamaro", new BigDecimal("80.00"));

    @Nested
    @DisplayName("Cliente")
    class ClienteTest {

        @Test
        void deveCriarClienteEInformarPerfilNaData() {
            Cliente cliente = new Cliente("Ana", "ana@email.com", LocalDate.of(2024, 1, 10));

            assertThat(cliente.getNome()).isEqualTo("Ana");
            assertThat(cliente.getEmail()).isEqualTo("ana@email.com");
            assertThat(cliente.getDataCadastro()).isEqualTo(LocalDate.of(2024, 1, 10));
            assertThat(cliente.getId()).isNull();
            assertThat(cliente.perfilEm(LocalDate.of(2026, 11, 20))).isEqualTo(PerfilCliente.BRONZE);
        }

        @Test
        void deveExigirNomeEDataDeCadastro() {
            assertThatThrownBy(() -> new Cliente(null, "x@x.com", LocalDate.now()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Cliente("  ", "x@x.com", LocalDate.now()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Cliente("Ana", "x@x.com", null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Livro")
    class LivroTest {

        @Test
        void deveCriarLivro() {
            assertThat(sommerville.getTitulo()).isEqualTo("Engenharia de Software");
            assertThat(sommerville.getAutor()).isEqualTo("Sommerville");
            assertThat(sommerville.getPreco()).isEqualByComparingTo("100.00");
            assertThat(sommerville.getId()).isNull();
        }

        @Test
        void deveExigirTituloEPrecoPositivo() {
            assertThatThrownBy(() -> new Livro(null, "a", BigDecimal.TEN)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Livro(" ", "a", BigDecimal.TEN)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Livro("t", "a", null)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Livro("t", "a", BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new Livro("t", "a", new BigDecimal("-0.01")))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("ItemCarrinho")
    class ItemCarrinhoTest {

        @Test
        void deveCalcularSubtotalDoItem() {
            ItemCarrinho item = new ItemCarrinho(delamaro, 3);

            assertThat(item.getLivro()).isSameAs(delamaro);
            assertThat(item.getQuantidade()).isEqualTo(3);
            assertThat(item.subtotal()).isEqualByComparingTo("240.00");
        }

        @Test
        @DisplayName("valor-limite: quantidade 1 e valida, 0 e invalida")
        void deveValidarQuantidadeMinima() {
            assertThat(new ItemCarrinho(delamaro, 1).getQuantidade()).isEqualTo(1);
            assertThatThrownBy(() -> new ItemCarrinho(delamaro, 0)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new ItemCarrinho(null, 1)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void deveSomarQuantidade() {
            ItemCarrinho item = new ItemCarrinho(delamaro, 1);
            item.somarQuantidade(2);

            assertThat(item.getQuantidade()).isEqualTo(3);
            assertThatThrownBy(() -> item.somarQuantidade(0)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Carrinho")
    class CarrinhoTest {

        private final Cliente cliente = new Cliente("Ana", "ana@email.com", LocalDate.of(2024, 1, 10));

        @Test
        void carrinhoNovoDeveEstarVazio() {
            Carrinho carrinho = new Carrinho(cliente);

            assertThat(carrinho.estaVazio()).isTrue();
            assertThat(carrinho.subtotal()).isEqualByComparingTo("0");
            assertThat(carrinho.getCliente()).isSameAs(cliente);
            assertThat(carrinho.getId()).isNull();
        }

        @Test
        void deveExigirCliente() {
            assertThatThrownBy(() -> new Carrinho(null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void deveAdicionarLivrosECalcularSubtotal() {
            Carrinho carrinho = new Carrinho(cliente);
            carrinho.adicionar(sommerville, 1);
            carrinho.adicionar(delamaro, 2);

            assertThat(carrinho.estaVazio()).isFalse();
            assertThat(carrinho.getItens()).hasSize(2);
            assertThat(carrinho.subtotal()).isEqualByComparingTo("260.00");
        }

        @Test
        void deveSomarQuantidadeQuandoLivroJaEstaNoCarrinho() {
            Carrinho carrinho = new Carrinho(cliente);
            carrinho.adicionar(sommerville, 1);
            carrinho.adicionar(sommerville, 2);

            assertThat(carrinho.getItens()).hasSize(1);
            assertThat(carrinho.getItens().get(0).getQuantidade()).isEqualTo(3);
            assertThat(carrinho.subtotal()).isEqualByComparingTo("300.00");
        }

        @Test
        void deveEsvaziarCarrinho() {
            Carrinho carrinho = new Carrinho(cliente);
            carrinho.adicionar(sommerville, 1);
            carrinho.esvaziar();

            assertThat(carrinho.estaVazio()).isTrue();
        }
    }

    @Nested
    @DisplayName("EnderecoEntrega")
    class EnderecoEntregaTest {

        @Test
        void deveCriarEndereco() {
            EnderecoEntrega endereco = new EnderecoEntrega(" 12900-000 ", "Rua A", "10", "Braganca Paulista", "SP");

            assertThat(endereco.getCep()).isEqualTo("12900-000");
            assertThat(endereco.getLogradouro()).isEqualTo("Rua A");
            assertThat(endereco.getNumero()).isEqualTo("10");
            assertThat(endereco.getCidade()).isEqualTo("Braganca Paulista");
            assertThat(endereco.getUf()).isEqualTo("SP");
        }

        @Test
        void deveExigirCepELogradouro() {
            assertThatThrownBy(() -> new EnderecoEntrega(null, "Rua A", "1", "c", "SP"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new EnderecoEntrega("  ", "Rua A", "1", "c", "SP"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new EnderecoEntrega("12900-000", null, "1", "c", "SP"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new EnderecoEntrega("12900-000", " ", "1", "c", "SP"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
