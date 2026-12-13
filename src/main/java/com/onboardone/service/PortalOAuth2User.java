
package com.onboardone.service;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Collection;
import java.util.Map;

public class PortalOAuth2User implements OAuth2User {

    private final OAuth2User delegate;
    private final String role;
    private final String username;

    public PortalOAuth2User(
            OAuth2User delegate,
            String role,
            String username) {
        this.delegate = delegate;
        this.role = role;
        this.username = username;
    }

    @Override
    public Map<String, Object> getAttributes() {
        return delegate.getAttributes();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return java.util.List.of(new SimpleGrantedAuthority(role));
    }

    @Override
    public String getName() {
        return username;
    }

    public String getRole() {
        return role;
    }
}
