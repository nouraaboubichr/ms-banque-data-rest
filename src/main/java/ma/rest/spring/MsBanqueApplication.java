package ma.rest.spring;

import ma.rest.spring.entities.Client;
import ma.rest.spring.entities.Compte;
import ma.rest.spring.entities.TypeCompte;
import ma.rest.spring.repositories.ClientRepository;
import ma.rest.spring.repositories.CompteRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.Date;

@SpringBootApplication
public class MsBanqueApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsBanqueApplication.class, args);
    }

    @Bean
    CommandLineRunner start(CompteRepository compteRepository, ClientRepository clientRepository) {
        return args -> {
            if (clientRepository.count() == 0 && compteRepository.count() == 0) {
                Client c1 = clientRepository.save(new Client(null, "Amal", "amal@example.com", new ArrayList<>()));
                Client c2 = clientRepository.save(new Client(null, "Ali", "ali@example.com", new ArrayList<>()));
                Date date = new Date();
                compteRepository.save(new Compte(null, soldeAleatoire(), date, TypeCompte.EPARGNE, c1));
                compteRepository.save(new Compte(null, soldeAleatoire(), date, TypeCompte.COURANT, c1));
                compteRepository.save(new Compte(null, soldeAleatoire(), date, TypeCompte.EPARGNE, c2));
                compteRepository.findAll().forEach(System.out::println);
            }
        };
    }

    private double soldeAleatoire() {
        return Math.round(Math.random() * 900000) / 100.0;
    }
}
