package fr.diner.philosopher;

import java.util.concurrent.TimeUnit;

import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Crée le client Curator, connecté au serveur ZooKeeper. */
@Configuration
public class ZookeeperConfig {

    /**
     * sessionTimeoutMs = 5000 : si ce philosophe plante, ZooKeeper s'en rend compte au bout
     * de ~5 s et supprime ses nœuds éphémères -> ses fourchettes sont libérées automatiquement.
     */
    @Bean(destroyMethod = "close")
    public CuratorFramework curator(PhilosopherConfig config) throws InterruptedException {
        CuratorFramework client = CuratorFrameworkFactory.builder()
                .connectString(config.zookeeper())
                .sessionTimeoutMs(5000)
                .connectionTimeoutMs(5000)
                .retryPolicy(new ExponentialBackoffRetry(1000, 5)) // réessaie si ZooKeeper n'est pas encore prêt
                .build();
        client.start();
        if (!client.blockUntilConnected(60, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Impossible de joindre ZooKeeper sur " + config.zookeeper());
        }
        System.out.println("Philosophe " + config.id() + " | connecté à ZooKeeper");
        return client;
    }
}