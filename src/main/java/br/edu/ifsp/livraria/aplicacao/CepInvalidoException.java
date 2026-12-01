package br.edu.ifsp.livraria.aplicacao;

public class CepInvalidoException extends RuntimeException {

    public CepInvalidoException(String cep) {
        super("CEP invalido: " + cep);
    }
}
