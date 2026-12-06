
package com.talenthub.identity.controller;

import com.talenthub.identity.dto.MembershipRoleAssignRequest;
import com.talenthub.identity.dto.RoleResponse;
import com.talenthub.identity.service.MembershipRoleService;
import com.talenthub.identity.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class RoleController {

    private final RoleService roleService;
    private final MembershipRoleService membershipRoleService;

    public RoleController(
            RoleService roleService,
            MembershipRoleService membershipRoleService
    ) {
        this.roleService = roleService;
        this.membershipRoleService = membershipRoleService;
    }

    @GetMapping("/roles")
    public List<RoleResponse> getRoles() {
        return roleService.getAllRoles()
                .stream()
                .map(RoleResponse::from)
                .toList();
    }

    @GetMapping("/tenant-memberships/{membershipId}/roles")
    public List<RoleResponse> getMembershipRoles(
            @PathVariable UUID membershipId
    ) {
        return membershipRoleService.getMembershipRoles(membershipId)
                .stream()
                .map(RoleResponse::from)
                .toList();
    }

    @PostMapping("/tenant-memberships/{membershipId}/roles")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignRole(
            @PathVariable UUID membershipId,
            @Valid @RequestBody MembershipRoleAssignRequest request
    ) {
        membershipRoleService.assignRole(
                membershipId, request.roleId()
        );
    }

    @DeleteMapping("/tenant-memberships/{membershipId}/roles/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeRole(
            @PathVariable UUID membershipId,
            @PathVariable UUID roleId
    ) {
        membershipRoleService.removeRole(membershipId, roleId);
    }
}
