package com.onboardone;

import com.onboardone.model.CandidateAccount;
import com.onboardone.repository.CandidateAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class OnboardOneApplication {
    public static void main(String[] args) { SpringApplication.run(OnboardOneApplication.class, args); }

    @Bean CommandLineRunner seedDemoCandidate(CandidateAccountRepository repository, PasswordEncoder encoder) {
        return args -> {
            if (!repository.existsByUsernameIgnoreCase("candidate")) {
                repository.save(new CandidateAccount("candidate", encoder.encode("Candidate@12345")));
            }
        };
    }
}
