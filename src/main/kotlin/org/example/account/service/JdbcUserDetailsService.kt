package org.example.account.service

import org.example.account.repository.RoleRepository
import org.example.account.repository.UserRepository
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class JdbcUserDetailsService(
    private val users: UserRepository,
    private val roles: RoleRepository,
) : UserDetailsService {

    override fun loadUserByUsername(username: String): UserDetails {
        val stored = users.findByEmail(username)
            ?: throw UsernameNotFoundException("User not found")
        return User.withUsername(stored.email)
            .password(stored.passwordHash)
            .accountLocked(stored.locked)
            .authorities(*roles.roleNamesOf(stored.id).toTypedArray())
            .accountLocked(stored.locked)
            .build()
    }
}
