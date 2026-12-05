package com.ecommerce.product.demo.inheritance.joined;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "jt_mentor")
public class JtMentor extends JtUser {
    private double averageRating;
}
