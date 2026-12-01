package br.edu.ifsp.livraria.dominio;

import jakarta.persistence.Embeddable;

@Embeddable
public class EnderecoEntrega {

    private String cep;
    private String logradouro;
    private String numero;
    private String cidade;
    private String uf;

    protected EnderecoEntrega() {
    }

    public EnderecoEntrega(String cep, String logradouro, String numero, String cidade, String uf) {
        if (cep == null || cep.isBlank()) {
            throw new IllegalArgumentException("CEP e obrigatorio");
        }
        if (logradouro == null || logradouro.isBlank()) {
            throw new IllegalArgumentException("Logradouro e obrigatorio");
        }
        this.cep = cep.trim();
        this.logradouro = logradouro;
        this.numero = numero;
        this.cidade = cidade;
        this.uf = uf;
    }

    public String getCep() {
        return cep;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getNumero() {
        return numero;
    }

    public String getCidade() {
        return cidade;
    }

    public String getUf() {
        return uf;
    }
}
