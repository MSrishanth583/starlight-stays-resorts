package com.starlight.property.repository;
import com.starlight.property.entity.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PropertyRepository extends JpaRepository<Property,Long> {
 List<Property> findByLocationContainingIgnoreCaseAndActiveTrue(String location);
}
