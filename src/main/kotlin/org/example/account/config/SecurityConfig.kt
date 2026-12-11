package org.example.account.config

import org.springframework.context.annotation.Bean
import org.springframework.http.HttpMethod
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.authorization.AuthorityAuthorizationManager
import org.springframework.security.authorization.AuthorizationManager
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.access.intercept.RequestAuthorizationContext

@Configuration
@EnableWebSecurity
class SecurityConfig {

    private companion object {
        const val ADMINISTRATOR = "ROLE_ADMINISTRATOR"
        const val ACCOUNTANT = "ROLE_ACCOUNTANT"
        const val USER = "ROLE_USER"

        fun anyOf(vararg roles: String): AuthorizationManager<RequestAuthorizationContext> =
            AuthorityAuthorizationManager.hasAnyAuthority(*roles)
    }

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
                accessDeniedHandler = RestAccessDeniedHandler()
            }
            headers {
                frameOptions { disable() }
            }
            sessionManagement {
                sessionCreationPolicy = SessionCreationPolicy.STATELESS
            }
            authorizeHttpRequests {
                authorize("/api/auth/signup", permitAll)
                authorize("/error", permitAll)
                authorize(HttpMethod.POST, "/api/auth/changepass", anyOf(USER, ACCOUNTANT, ADMINISTRATOR))
                authorize(HttpMethod.GET, "/api/empl/payment", anyOf(USER, ACCOUNTANT))
                authorize(HttpMethod.POST, "/api/acct/payments", anyOf(ACCOUNTANT))
                authorize(HttpMethod.PUT, "/api/acct/payments", anyOf(ACCOUNTANT))
                authorize(HttpMethod.GET, "/api/admin/user", anyOf(ADMINISTRATOR))
                authorize(HttpMethod.DELETE, "/api/admin/user/*", anyOf(ADMINISTRATOR))
                authorize(HttpMethod.PUT, "/api/admin/user/role", anyOf(ADMINISTRATOR))
                authorize(anyRequest, denyAll)
            }
        }
        return http.build()
    }
}
