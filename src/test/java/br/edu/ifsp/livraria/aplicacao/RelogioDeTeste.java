package br.edu.ifsp.livraria.aplicacao;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

class RelogioDeTeste extends Clock {

    private Instant instante;

    RelogioDeTeste(LocalDateTime agora) {
        this.instante = agora.toInstant(ZoneOffset.UTC);
    }

    void avancar(Duration duracao) {
        instante = instante.plus(duracao);
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public Instant instant() {
        return instante;
    }
}
