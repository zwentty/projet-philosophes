package fr.diner.philosopher.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import fr.diner.philosopher.config.PhilosopherProperties;

/**
 * Exécute la boucle infinie du philosophe dans un thread dédié.
 * Démarrée automatiquement avec l'application (si {@code philosopher.auto-start=true})
 * et arrêtée proprement à l'extinction ; pilotable aussi via l'API REST.
 */
public class PhilosopherRunner implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(PhilosopherRunner.class);

    private final Philosopher philosopher;
    private final PhilosopherProperties props;
    private volatile Thread worker;

    public PhilosopherRunner(Philosopher philosopher, PhilosopherProperties props) {
        this.philosopher = philosopher;
        this.props = props;
    }

    @Override
    public synchronized void start() {
        if (isRunning()) {
            return;
        }
        Thread t = new Thread(this::loop, "philosopher-" + props.id());
        t.setDaemon(true);
        worker = t;
        t.start();
        log.info("[{}] Démarrage de la boucle de vie", props.name());
    }

    private void loop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                philosopher.runOneCycle();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                log.error("[{}] Erreur inattendue dans le cycle de vie", props.name(), e);
            }
        }
        log.info("[{}] Boucle de vie arrêtée", props.name());
    }

    @Override
    public synchronized void stop() {
        Thread t = worker;
        if (t == null) {
            return;
        }
        t.interrupt();
        try {
            t.join(2_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        worker = null;
    }

    @Override
    public boolean isRunning() {
        Thread t = worker;
        return t != null && t.isAlive();
    }

    @Override
    public boolean isAutoStartup() {
        return props.autoStart();
    }
}
