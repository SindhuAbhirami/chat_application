package com.example.chat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootApplication
public class ChatApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChatApplication.class, args);
    }

    // Bean to create a "system" user on application startup if it doesn't exist
    @Bean
    public CommandLineRunner createSystemUser(UserRepository userRepository) {
        return args -> {
            if (userRepository.findByUsername("system").isEmpty()) {
                User systemUser = new User();
                systemUser.setName("System");
                systemUser.setPhoneNumber("0000000000");
                systemUser.setUsername("system");
                systemUser.setPasswordHash(new BCryptPasswordEncoder().encode("systempass")); // Dummy password for system user
                userRepository.save(systemUser);
                System.out.println(">>> Created 'system' user for system messages.");
            }
        };
    }
}