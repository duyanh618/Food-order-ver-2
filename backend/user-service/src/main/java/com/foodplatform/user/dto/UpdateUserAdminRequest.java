package com.foodplatform.user.dto;

import com.foodplatform.user.entity.Role;

public class UpdateUserAdminRequest {
    private Role role;
    private Boolean active;

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
