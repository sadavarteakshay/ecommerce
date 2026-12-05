package com.ecommerce.notification.events;

/** Payload of user.signed-up (the producer is user-service). */
public record UserSignedUp(String userId, String email, String name) {
}
