package com.onboardone.service;


import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.net.URL;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class PortalOidcUser implements OidcUser {

    private final OidcUser delegate;
    private final String role;
    private final String username;

    public PortalOidcUser(
            OidcUser delegate,
            String role,
            String username) {
        this.delegate = delegate;
        this.role = role;
        this.username = username;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role));
    }

    @Override
    public Map<String, Object> getAttributes() {
        return delegate.getAttributes();
    }
    @Override
    public OidcIdToken getIdToken() {
        return delegate.getIdToken();
    }
    @Override
    public Map<String, Object> getClaims() {
        return delegate.getClaims();
    }

    @Override
    public String getName() {
        return username;
    }

    @Override
    public String getSubject() {
        return delegate.getSubject();
    }

    @Override
    public URL getIssuer() {
        return delegate.getIssuer();
    }

    @Override
    public String getClaimAsString(String claim) {
        return delegate.getClaimAsString(claim);
    }

    @Override
    public <T> T getClaim(String claim) {
        return delegate.getClaim(claim);
    }

    @Override
    public java.time.Instant getIssuedAt() {
        return delegate.getIssuedAt();
    }

    @Override
    public java.time.Instant getExpiresAt() {
        return delegate.getExpiresAt();
    }

    @Override
    public String getAccessTokenHash() {
        return delegate.getAccessTokenHash();
    }

    @Override
    public OidcUserInfo getUserInfo() {
        return delegate.getUserInfo();
    }

    public String getRole() {
        return role;
    }
}
