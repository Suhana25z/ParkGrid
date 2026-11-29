package parkgrid.dto;

import parkgrid.entity.AuthProvider;
import parkgrid.entity.Role;
import parkgrid.entity.User;

/** Safe view of a user - never contains the password. */
public class UserResponse {

    private final Long id;
    private final String name;
    private final String email;
    private final Role role;
    private final AuthProvider provider;

    public UserResponse(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
        this.role = user.getRole();
        this.provider = user.getProvider();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public AuthProvider getProvider() {
        return provider;
    }
}
