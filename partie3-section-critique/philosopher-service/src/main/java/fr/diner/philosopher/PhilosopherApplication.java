package fr.diner.philosopher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan   // Spring cherche les classes de config (PhilosopherConfig)
public class PhilosopherApplication {

    public static void main(String[] args) {
        // On démarre Spring, puis on lance la vie du philosophe (boucle infinie).
        SpringApplication.run(PhilosopherApplication.class, args)
                .getBean(PhilosopherService.class)
                .live();
    }
}
