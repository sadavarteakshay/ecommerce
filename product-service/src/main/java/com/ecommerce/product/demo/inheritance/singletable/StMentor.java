package com.ecommerce.product.demo.inheritance.singletable;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@DiscriminatorValue("MENTOR")
public class StMentor extends StUser {
    private Double averageRating;
}
