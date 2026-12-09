package org.example.account.config

import org.springframework.context.annotation.Bean
import org.springframework.http.HttpMethod
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder(13)

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        val restAuthenticationEntryPoint = RestAuthenticationEntryPoint()
        http {
            csrf { disable() }
            httpBasic {
                authenticationEntryPoint = restAuthenticationEntryPoint
            }
            exceptionHandling {
                authenticationEntryPoint = restAuthenticationEntryPoint
            }
            headers {
                frameOptions { disable() }
            }
            sessionManagement {
                sessionCreationPolicy = SessionCreationPolicy.STATELESS
            }
            authorizeHttpRequests {
                authorize("/api/auth/signup", permitAll)
                authorize(HttpMethod.POST, "/api/acct/payments", permitAll)
                authorize(HttpMethod.PUT, "/api/acct/payments", permitAll)
                authorize("/error", permitAll)
                authorize(anyRequest, authenticated)
            }
        }
        return http.build()
    }
}
