package com.ecommerce.product.demo.inheritance.joined;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "jt_student")
public class JtStudent extends JtUser {
    private String batch;
}
