package fr.diner.philosopher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PhilosopherApplication {

    public static void main(String[] args) {
        // On démarre Spring, puis on lance la vie du philosophe (boucle infinie).
        SpringApplication.run(PhilosopherApplication.class, args)
                .getBean(PhilosopherService.class)
                .live();
    }
}
