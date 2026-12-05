package com.ecommerce.notification.repositories;

import com.ecommerce.notification.entities.UserContact;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserContactRepository extends JpaRepository<UserContact, String> {
}
