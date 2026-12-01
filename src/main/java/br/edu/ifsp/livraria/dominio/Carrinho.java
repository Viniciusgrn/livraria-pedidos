package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
public class Carrinho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    private Cliente cliente;
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "carrinho_id")
    private List<ItemCarrinho> itens = new ArrayList<>();

    protected Carrinho() {
    }

    public Carrinho(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente e obrigatorio");
        }
        this.cliente = cliente;
    }

    public void adicionar(Livro livro, int quantidade) {
        for (ItemCarrinho item : itens) {
            if (item.getLivro().equals(livro)) {
                item.somarQuantidade(quantidade);
                return;
            }
        }
        itens.add(new ItemCarrinho(livro, quantidade));
    }

    public boolean estaVazio() {
        return itens.isEmpty();
    }

    public BigDecimal subtotal() {
        BigDecimal soma = BigDecimal.ZERO;
        for (ItemCarrinho item : itens) {
            soma = soma.add(item.subtotal());
        }
        return soma;
    }

    public void esvaziar() {
        itens.clear();
    }

    public Long getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public List<ItemCarrinho> getItens() {
        return Collections.unmodifiableList(itens);
    }
}
