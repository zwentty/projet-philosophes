package fr.diner.philosopher;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PhilosopherApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhilosopherApplication.class, args);
    }

    /** Une fois connecté à ZooKeeper et le serveur démarré, le philosophe commence à vivre. */
    @Bean
    CommandLineRunner start(Philosopher philosopher) {
        return args -> new Thread(philosopher::live, "philosophe").start();
    }
}