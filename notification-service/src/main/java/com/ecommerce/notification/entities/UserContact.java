package com.ecommerce.notification.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_contacts")
public class UserContact {

    @Id
    private String userId;

    private String email;

    private String name;

    private LocalDateTime createdAt = LocalDateTime.now();

    public UserContact(String userId, String email, String name) {
        this.userId = userId;
        this.email = email;
        this.name = name;
    }
}
