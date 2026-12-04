package com.hotel.management.security;

import com.hotel.management.entity.PasswordHasher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class HotelPasswordEncoder implements PasswordEncoder {

	@Override
	public String encode(CharSequence rawPassword) {
		return PasswordHasher.hash(rawPassword != null ? rawPassword.toString() : null);
	}

	@Override
	public boolean matches(CharSequence rawPassword, String encodedPassword) {
		if (rawPassword == null || encodedPassword == null) {
			return false;
		}
		return PasswordHasher.verify(rawPassword.toString(), encodedPassword);
	}
}
