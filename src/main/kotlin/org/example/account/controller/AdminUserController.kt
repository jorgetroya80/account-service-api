package org.example.account.controller

import org.example.account.dto.DeleteUserResponse
import org.example.account.dto.RoleChangeRequest
import org.example.account.dto.UserResponse
import org.example.account.service.AdminUserService
import org.example.account.service.RoleService
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/user")
class AdminUserController(
    private val admin: AdminUserService,
    private val roles: RoleService,
) {

    @GetMapping
    fun list(): List<UserResponse> = admin.list()

    @DeleteMapping("/{email}")
    fun delete(@PathVariable email: String): DeleteUserResponse =
        DeleteUserResponse(user = admin.delete(email), status = "Deleted successfully!")

    @PutMapping("/role")
    fun changeRole(@RequestBody request: RoleChangeRequest): UserResponse =
        roles.change(request.user ?: "", request.role ?: "", request.operation)
}
