package com.starlight.property.controller;

import com.starlight.property.entity.Property;
import com.starlight.property.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class PropertyControllerTest {
    private final Map<Long, Property> properties = new LinkedHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private PropertyController controller;

    @BeforeEach void setUp() {
        properties.clear(); ids.set(0);
        PropertyRepository repository = fake((method, args) -> switch (method) {
            case "save" -> { Property p = (Property) args[0]; if (p.getId() == null) p.setId(ids.incrementAndGet()); properties.put(p.getId(), p); yield p; }
            case "findById" -> Optional.ofNullable(properties.get(args[0]));
            case "findAll" -> new ArrayList<>(properties.values());
            case "delete" -> { properties.remove(((Property) args[0]).getId()); yield null; }
            case "findByLocationContainingIgnoreCaseAndActiveTrue" -> properties.values().stream()
                    .filter(Property::isActive)
                    .filter(p -> p.getLocation().toLowerCase(Locale.ROOT).contains(((String) args[0]).toLowerCase(Locale.ROOT)))
                    .toList();
            default -> throw new UnsupportedOperationException(method);
        });
        controller = new PropertyController(repository);
    }

    @Test void createPersistsProperty() {
        Property saved = controller.create(property("Moonrise", "Chennai"));
        assertEquals(1L, saved.getId());
        assertEquals("Moonrise", properties.get(saved.getId()).getName());
    }

    @Test void createRequiresNameAndLocation() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.create(property(" ", "Chennai")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertTrue(properties.isEmpty());
    }

    @Test void searchUsesActiveCaseInsensitiveLocationMatch() {
        controller.create(property("Moonrise", "Chennai"));
        controller.create(property("Harbor", "Mumbai"));
        Property inactive = property("Old", "Chennai"); inactive.setActive(false); controller.create(inactive);

        List<Property> result = controller.search("ENNAI");

        assertEquals(1, result.size());
        assertEquals("Moonrise", result.get(0).getName());
    }

    @Test void updateAndDeleteUseExistingProperty() {
        Property stored = controller.create(property("Old", "Pune"));
        Property input = property("New", "Goa");

        Property updated = controller.update(stored.getId(), input);
        assertEquals("New", updated.getName());
        assertEquals("Goa", updated.getLocation());

        controller.delete(stored.getId());
        assertTrue(properties.isEmpty());
    }

    private Property property(String name, String location) {
        Property p = new Property(); p.setName(name); p.setLocation(location); return p;
    }

    @SuppressWarnings("unchecked")
    private static PropertyRepository fake(Invocation invocation) {
        return (PropertyRepository) Proxy.newProxyInstance(PropertyRepository.class.getClassLoader(),
                new Class<?>[]{PropertyRepository.class},
                (proxy, method, args) -> invocation.call(method.getName(), args == null ? new Object[0] : args));
    }

    @FunctionalInterface private interface Invocation { Object call(String method, Object[] args); }
}
