package br.edu.ifsp.livraria.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

@Component
public class RelogioAjustavel extends Clock {

    private final Clock base = Clock.systemDefaultZone();
    private Duration deslocamento = Duration.ZERO;

    public synchronized void avancar(Duration duracao) {
        deslocamento = deslocamento.plus(duracao);
    }

    public synchronized void reiniciar() {
        deslocamento = Duration.ZERO;
    }

    @Override
    public ZoneId getZone() {
        return base.getZone();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    @Override
    public synchronized Instant instant() {
        return base.instant().plus(deslocamento);
    }
}
