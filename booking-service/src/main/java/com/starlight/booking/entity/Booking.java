package com.starlight.booking.entity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity @Table(name="bookings")
public class Booking {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long userId;
 @Column(nullable=false) private Long roomId;
 @Column(nullable=false) private LocalDate checkIn;
 @Column(nullable=false) private LocalDate checkOut;
 @Column(nullable=false) private String status="CONFIRMED";
 private double totalAmount;
 public Booking(){}
 public Long getId(){return id;} public Long getUserId(){return userId;} public Long getRoomId(){return roomId;}
 public LocalDate getCheckIn(){return checkIn;} public LocalDate getCheckOut(){return checkOut;} public String getStatus(){return status;} public double getTotalAmount(){return totalAmount;}
 public void setId(Long v){id=v;} public void setUserId(Long v){userId=v;} public void setRoomId(Long v){roomId=v;} public void setCheckIn(LocalDate v){checkIn=v;}
 public void setCheckOut(LocalDate v){checkOut=v;} public void setStatus(String v){status=v;} public void setTotalAmount(double v){totalAmount=v;}
}
