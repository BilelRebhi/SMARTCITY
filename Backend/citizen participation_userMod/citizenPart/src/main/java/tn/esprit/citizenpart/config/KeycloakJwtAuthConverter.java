package tn.esprit.citizenpart.config;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

final class KeycloakJwtAuthConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
    private final String clientId;
    private final JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();

    KeycloakJwtAuthConverter(String clientId) {
        this.clientId = clientId;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        var authorities = new HashSet<>(scopes.convert(jwt));
        // All four municipal roles may manage their own profile, scoped by JWT subject.
        if (jwt.getClaims().get("realm_access") instanceof Map<?, ?> realm
                && realm.get("roles") instanceof Collection<?> roles) {
            if (roles.contains("CITIZEN") || roles.contains("MUNICIPAL_AGENT") || roles.contains("TECHNICIAN")) {
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }
            if (roles.contains("ADMIN")) {
                authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }
        }
        if (jwt.getClaims().get("resource_access") instanceof Map<?, ?> clients
                && clients.get(clientId) instanceof Map<?, ?> client
                && client.get("roles") instanceof Collection<?> roles) {
            if (roles.contains("user")) {
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }
            if (roles.contains("admin")) {
                authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            }
        }
        return authorities;
    }
}
