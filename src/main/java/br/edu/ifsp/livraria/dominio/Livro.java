package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;

@Entity
public class Livro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String autor;
    private BigDecimal preco;

    protected Livro() {
    }

    public Livro(String titulo, String autor, BigDecimal preco) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("Titulo do livro e obrigatorio");
        }
        if (preco == null || preco.signum() <= 0) {
            throw new IllegalArgumentException("Preco do livro deve ser maior que zero");
        }
        this.titulo = titulo;
        this.autor = autor;
        this.preco = preco;
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getAutor() {
        return autor;
    }

    public BigDecimal getPreco() {
        return preco;
    }
}
