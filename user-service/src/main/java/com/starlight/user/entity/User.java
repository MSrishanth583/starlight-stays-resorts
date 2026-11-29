package com.starlight.user.entity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
@Entity @Table(name="users")
public class User {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false,unique=true) private String email;
 @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
 @Column(nullable=false) private String password;
 @Column(nullable=false) private String role="USER";
 public User() {}
 public User(String name,String email,String password,String role){this.name=name;this.email=email;this.password=password;this.role=role;}
 public Long getId(){return id;} public String getName(){return name;} public String getEmail(){return email;} public String getPassword(){return password;} public String getRole(){return role;}
 public void setId(Long id){this.id=id;} public void setName(String v){name=v;} public void setEmail(String v){email=v;} public void setPassword(String v){password=v;} public void setRole(String v){role=v;}
}
