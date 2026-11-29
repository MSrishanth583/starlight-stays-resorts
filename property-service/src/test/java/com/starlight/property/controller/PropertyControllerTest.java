package com.starlight.property.controller;

import com.starlight.property.entity.Property;
import com.starlight.property.repository.PropertyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PropertyControllerTest {

    @Mock
    private PropertyRepository repo;

    private PropertyController controller;

    @BeforeEach
    void setUp() {
        controller = new PropertyController(repo);
    }

    @Test
    void createPropertySavesValidPropertyAndRejectsInvalid() {
        Property valid = property(null, "Starlight Goa", "Goa");
        Property saved = property(1L, "Starlight Goa", "Goa");
        when(repo.save(valid)).thenReturn(saved);

        Property result = controller.create(valid);
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Starlight Goa");

        Property invalid = property(null, " ", "Goa");
        assertThatThrownBy(() -> controller.create(invalid))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void retrievePropertyReturnsAllOrByIdOrThrowsNotFound() {
        Property p1 = property(1L, "Starlight Goa", "Goa");
        when(repo.findAll()).thenReturn(List.of(p1));
        when(repo.findById(1L)).thenReturn(Optional.of(p1));
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThat(controller.all()).hasSize(1);
        assertThat(controller.get(1L).getLocation()).isEqualTo("Goa");
        assertThatThrownBy(() -> controller.get(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void updatePropertyModifiesFields() {
        Property existing = property(1L, "Old Name", "Old Loc");
        Property updateInput = property(null, "Starlight Udaipur", "Udaipur");
        updateInput.setAddress("Lake Pichola");
        updateInput.setContactNumber("9999999999");
        updateInput.setDescription("Heritage Resort");
        updateInput.setActive(true);

        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.save(any(Property.class))).thenAnswer(inv -> inv.getArgument(0));

        Property updated = controller.update(1L, updateInput);
        assertThat(updated.getName()).isEqualTo("Starlight Udaipur");
        assertThat(updated.getLocation()).isEqualTo("Udaipur");
        assertThat(updated.getAddress()).isEqualTo("Lake Pichola");
    }

    @Test
    void deletePropertyRemovesExistingAndThrowsIfMissing() {
        Property existing = property(1L, "Starlight Goa", "Goa");
        when(repo.findById(1L)).thenReturn(Optional.of(existing));
        when(repo.findById(404L)).thenReturn(Optional.empty());

        controller.delete(1L);
        verify(repo).delete(existing);

        assertThatThrownBy(() -> controller.delete(404L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void searchByLocationQueriesActiveProperties() {
        Property goa = property(1L, "Starlight Goa", "Goa");
        when(repo.findByLocationContainingIgnoreCaseAndActiveTrue("goa")).thenReturn(List.of(goa));

        List<Property> found = controller.search("goa");
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getName()).isEqualTo("Starlight Goa");
    }

    private Property property(Long id, String name, String location) {
        Property p = new Property();
        p.setId(id);
        p.setName(name);
        p.setLocation(location);
        p.setActive(true);
        return p;
    }
}
