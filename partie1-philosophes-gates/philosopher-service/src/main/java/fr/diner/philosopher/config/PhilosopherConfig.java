package fr.diner.philosopher.config;

import java.time.Clock;
import java.util.Random;

import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import fr.diner.philosopher.client.HttpMonitorClient;
import fr.diner.philosopher.clock.LogicalClock;
import fr.diner.philosopher.core.EventPublisher;
import fr.diner.philosopher.core.Philosopher;
import fr.diner.philosopher.core.PhilosopherRunner;
import fr.diner.philosopher.core.Sleeper;

/** Assemblage des composants du philosophe. */
@Configuration
public class PhilosopherConfig {

    @Bean
    LogicalClock logicalClock() {
        return new LogicalClock();
    }

    @Bean
    EventPublisher eventPublisher(RestClient.Builder builder, PhilosopherProperties props) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(props.httpTimeout())
                .withReadTimeout(props.httpTimeout());
        RestClient restClient = builder
                .baseUrl(props.monitorUrl())
                .requestFactory(ClientHttpRequestFactories.get(settings))
                .build();
        return new HttpMonitorClient(restClient);
    }

    @Bean
    Philosopher philosopher(PhilosopherProperties props, LogicalClock clock, EventPublisher publisher) {
        return new Philosopher(props, clock, publisher, Sleeper.real(), new Random(),
                Clock.systemUTC(), System.currentTimeMillis());
    }

    @Bean
    PhilosopherRunner philosopherRunner(Philosopher philosopher, PhilosopherProperties props) {
        return new PhilosopherRunner(philosopher, props);
    }
}
