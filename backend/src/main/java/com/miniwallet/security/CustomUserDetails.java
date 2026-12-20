package com.miniwallet.security;

import java.time.LocalDateTime;
import java.util.Collection;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.miniwallet.entity.User;
import com.miniwallet.entity.enums.AccountStatus;
import com.miniwallet.entity.enums.Role;
import java.util.List;

import lombok.Getter;

@Getter
public class CustomUserDetails implements UserDetails {
		
		private final Long id;
		private final String username;
		private final String password;
		private final Role role;
		private final AccountStatus accountStatus;
		private final LocalDateTime lockedUntil;
		
		public CustomUserDetails(User user) {
			this.id = user.getId();
			this.username = user.getUsername();
			this.password = user.getPassword();
			this.role = user.getRole();
			this.accountStatus = user.getAccountStatus();
			this.lockedUntil = user.getLockedUntil();
		}
		
		@Override
		public Collection<? extends GrantedAuthority> getAuthorities() {
			return List.of(new SimpleGrantedAuthority(role.name()));
		}
		
		@Override
		public String getPassword() {
			return password;
		}
		
		@Override
	    public String getUsername() {
	        return username;
	    }
		
		@Override 
		public boolean isAccountNonLocked() {
			if(accountStatus == AccountStatus.LOCKED) {
				return lockedUntil != null && lockedUntil.isBefore(LocalDateTime.now());
			}
			return true;
		}
		
		@Override
		public boolean isEnabled() {
			return accountStatus != AccountStatus.BANNED;
		}
	

}
