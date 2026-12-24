package com.inventory.supplier.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(min = 3, max = 100)
    private String name;

    @Email(regexp = "^[a-zA-Z\\d]([a-zA-Z\\d_-]*[a-zA-Z\\d])?(\\.[a-zA-Z\\d]([a-zA-Z\\d_-]*[a-zA-Z\\d])?)*" +
            "@[a-zA-Z\\d]([a-zA-Z\\d-]*[a-zA-Z\\d])?(\\.[a-zA-Z\\d]([a-zA-Z\\d-]*[a-zA-Z\\d])?)*\\.[a-zA-Z]{2,}$")
    @Size(max = 254)
    private String email;

    @Size(max = 250)
    private String address;

    @Size(max = 30)
    private String telephone;

    private boolean active = true;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    public Supplier() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public boolean isActive() {
        return active;
    }

    public void activate() {
        active = true;
    }

    public void deactivate() {
        active = false;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}