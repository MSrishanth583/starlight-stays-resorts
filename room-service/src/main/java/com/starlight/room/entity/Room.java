package com.starlight.room.entity;
import jakarta.persistence.*;
@Entity @Table(name="rooms")
public class Room {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(unique=true,nullable=false) private String roomNumber;
 @Column(nullable=false) private String roomType;
 @Column(nullable=false) private double price;
 @Column(nullable=false) private int capacity;
 private String status="AVAILABLE";
 private String description;
 private Long propertyId;
 public Room() {}
 public Long getId(){return id;} public String getRoomNumber(){return roomNumber;} public String getRoomType(){return roomType;}
 public double getPrice(){return price;} public int getCapacity(){return capacity;} public String getStatus(){return status;}
 public String getDescription(){return description;} public Long getPropertyId(){return propertyId;}
 public void setId(Long v){id=v;} public void setRoomNumber(String v){roomNumber=v;} public void setRoomType(String v){roomType=v;}
 public void setPrice(double v){price=v;} public void setCapacity(int v){capacity=v;} public void setStatus(String v){status=v;}
 public void setDescription(String v){description=v;} public void setPropertyId(Long v){propertyId=v;}
}
