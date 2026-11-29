package com.starlight.property.entity;
import jakarta.persistence.*;
@Entity
@Table(name="properties")
public class Property {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String location;
 private String address;
 private String contactNumber;
 private String description;
 private boolean active=true;
 public Property() {}
 public Long getId(){return id;} public String getName(){return name;} public String getLocation(){return location;}
 public String getAddress(){return address;} public String getContactNumber(){return contactNumber;}
 public String getDescription(){return description;} public boolean isActive(){return active;}
 public void setId(Long v){id=v;} public void setName(String v){name=v;} public void setLocation(String v){location=v;}
 public void setAddress(String v){address=v;} public void setContactNumber(String v){contactNumber=v;}
 public void setDescription(String v){description=v;} public void setActive(boolean v){active=v;}
}
