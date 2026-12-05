package com.ecommerce.product.demo.inheritance.mappedsuperclass;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "ms_mentor")
public class MsMentor extends MsUser {
    private double averageRating;
}
