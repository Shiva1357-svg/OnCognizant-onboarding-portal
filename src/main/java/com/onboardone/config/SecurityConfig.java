
package com.onboardone.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.onboardone.service.CustomOAuth2UserService;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    OAuth2AuthorizationRequestResolver authorizationRequestResolver(
            ClientRegistrationRepository repository) {

        DefaultOAuth2AuthorizationRequestResolver resolver =
                new DefaultOAuth2AuthorizationRequestResolver(
                        repository, "/oauth2/authorization");

        resolver.setAuthorizationRequestCustomizer(
                customizer -> customizer.additionalParameters(
                        params -> params.put("prompt", "select_account")
                )
        );

        return resolver;
    }

    @Bean
    FilterRegistrationBean<MfaEnforcementFilter> mfaFilterRegistration(
            MfaEnforcementFilter filter) {

        FilterRegistrationBean<MfaEnforcementFilter> registration =
                new FilterRegistrationBean<>(filter);

        registration.setEnabled(false);

        return registration;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            OAuth2AuthorizationRequestResolver authorizationRequestResolver,
            CustomOAuth2UserService customOAuth2UserService,
            AuthenticationSuccessHandler candidateLoginSuccessHandler,
            MfaEnforcementFilter mfaEnforcementFilter)
            throws Exception {

        return http

            .csrf(csrf -> csrf
                .ignoringRequestMatchers("/h2-console/**")
            )

            .authorizeHttpRequests(auth -> auth
            		.requestMatchers(
            			    "/",
            			    "/login",
            			    "/login/**",  // ADD THIS LINE
            			    "/register",
            			    "/register/**",
            			    "/oauth2/**",
            			    "/css/**",
            			    "/images/**",
            			    "/documents/**",
            			    "/error",
            			    "/h2-console/**"
            			).permitAll()



                .requestMatchers("/mfa/**").authenticated()
                .requestMatchers("/debug-auth").authenticated()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(candidateLoginSuccessHandler)
                .permitAll()
            )

            .oauth2Login(oauth -> oauth
                .loginPage("/login")
                .authorizationEndpoint(endpoint ->
                    endpoint.authorizationRequestResolver(
                        authorizationRequestResolver
                    )
                )
                .userInfoEndpoint(userInfo ->
                    userInfo.oidcUserService(customOAuth2UserService)
                )
                .successHandler(candidateLoginSuccessHandler)
            )

            .addFilterAfter(
                mfaEnforcementFilter,
                UsernamePasswordAuthenticationFilter.class
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessUrl("/login")
                .permitAll()
            )

            .headers(headers -> headers
                .frameOptions(frame -> frame.sameOrigin())
            )

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            )

            .build();
    }
}
