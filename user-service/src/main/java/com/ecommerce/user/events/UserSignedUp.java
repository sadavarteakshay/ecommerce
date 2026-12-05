package com.ecommerce.user.events;

/** Payload of the user.signed-up topic. */
public record UserSignedUp(String userId, String email, String name) {
}
