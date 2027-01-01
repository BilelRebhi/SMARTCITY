package com.smartcity.urbanincident.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Component
public class KeycloakJwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final String CLIENT_ID = "urban-incident-service";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = new ArrayList<>();
        extractRoles(jwt.getClaim("realm_access"), authorities);
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null && resourceAccess.get(CLIENT_ID) instanceof Map<?, ?> clientAccess) {
            extractRoles(clientAccess, authorities);
        }
        return new JwtAuthenticationToken(jwt, authorities, jwt.getClaimAsString("preferred_username"));
    }

    private void extractRoles(Object accessClaim, Collection<GrantedAuthority> authorities) {
        if (!(accessClaim instanceof Map<?, ?> access)) {
            return;
        }
        Object roles = access.get("roles");
        if (!(roles instanceof Collection<?> roleList)) {
            return;
        }
        for (Object role : roleList) {
            String value = String.valueOf(role);
            if (!value.startsWith("ROLE_")) {
                value = "ROLE_" + value;
            }
            authorities.add(new SimpleGrantedAuthority(value.toUpperCase()));
        }
    }
}
