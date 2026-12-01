package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDate;

@Entity
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nome;
    private String email;
    private LocalDate dataCadastro;

    protected Cliente() {
    }

    public Cliente(String nome, String email, LocalDate dataCadastro) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do cliente e obrigatorio");
        }
        if (dataCadastro == null) {
            throw new IllegalArgumentException("Data de cadastro e obrigatoria");
        }
        this.nome = nome;
        this.email = email;
        this.dataCadastro = dataCadastro;
    }

    public PerfilCliente perfilEm(LocalDate hoje) {
        return PerfilCliente.porVinculo(dataCadastro, hoje);
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public LocalDate getDataCadastro() {
        return dataCadastro;
    }
}
