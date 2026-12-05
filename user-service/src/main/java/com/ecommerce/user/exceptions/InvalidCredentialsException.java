package com.ecommerce.user.exceptions;

/** Deliberately vague: it never says whether the email or the password was wrong. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
