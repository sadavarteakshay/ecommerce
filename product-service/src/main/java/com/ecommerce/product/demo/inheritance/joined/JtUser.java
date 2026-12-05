package com.ecommerce.product.demo.inheritance.joined;

import com.ecommerce.product.entities.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "jt_user")
@Inheritance(strategy = InheritanceType.JOINED)
public class JtUser extends BaseEntity {
    private String name;
}
