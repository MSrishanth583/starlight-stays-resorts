package com.starlight.property.controller;
import com.starlight.property.entity.Property;
import com.starlight.property.repository.PropertyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@RestController
@RequestMapping("/api/properties")
public class PropertyController {
 private final PropertyRepository repo;
 public PropertyController(PropertyRepository repo){this.repo=repo;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)
 public Property create(@RequestBody Property p){
  if(p.getName()==null || p.getName().isBlank() || p.getLocation()==null || p.getLocation().isBlank())
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Property name and location are required");
  return repo.save(p);
 }
 @GetMapping public List<Property> all(){return repo.findAll();}
 @GetMapping("/{id}") public Property get(@PathVariable Long id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Property not found"));}
 @GetMapping("/search") public List<Property> search(@RequestParam String location){return repo.findByLocationContainingIgnoreCaseAndActiveTrue(location);}
 @PutMapping("/{id}") public Property update(@PathVariable Long id,@RequestBody Property input){
  if(input==null || input.getName()==null || input.getName().isBlank() || input.getLocation()==null || input.getLocation().isBlank())
   throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Property name and location are required");
  Property p=get(id); p.setName(input.getName()); p.setLocation(input.getLocation()); p.setAddress(input.getAddress());
  p.setContactNumber(input.getContactNumber()); p.setDescription(input.getDescription()); p.setActive(input.isActive()); return repo.save(p);
 }
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id){repo.delete(get(id));}
}
