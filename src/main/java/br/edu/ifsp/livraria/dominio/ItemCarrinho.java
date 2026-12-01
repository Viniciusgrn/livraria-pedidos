package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;

@Entity
public class ItemCarrinho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Livro livro;
    private int quantidade;

    protected ItemCarrinho() {
    }

    public ItemCarrinho(Livro livro, int quantidade) {
        if (livro == null) {
            throw new IllegalArgumentException("Livro e obrigatorio");
        }
        if (quantidade < 1) {
            throw new IllegalArgumentException("Quantidade deve ser de no minimo 1");
        }
        this.livro = livro;
        this.quantidade = quantidade;
    }

    public void somarQuantidade(int adicional) {
        if (adicional < 1) {
            throw new IllegalArgumentException("Quantidade deve ser de no minimo 1");
        }
        this.quantidade += adicional;
    }

    public BigDecimal subtotal() {
        return livro.getPreco().multiply(BigDecimal.valueOf(quantidade));
    }

    public Livro getLivro() {
        return livro;
    }

    public int getQuantidade() {
        return quantidade;
    }
}
