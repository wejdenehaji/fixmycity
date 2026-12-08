package tn.fixmycity.organization.common;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class RoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {
    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        List<GrantedAuthority> list = new ArrayList<>();
        String role = jwt.getClaimAsString("role");
        if (role != null) list.add(new SimpleGrantedAuthority("ROLE_" + role));
        return list;
    }
}
