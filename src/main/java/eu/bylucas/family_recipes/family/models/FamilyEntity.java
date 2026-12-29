package eu.bylucas.family_recipes.family.models;

import java.util.UUID;

import eu.bylucas.family_recipes.common.validation.ValidName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "family")
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class FamilyEntity {
    @Id @GeneratedValue private UUID id;

    @Column(nullable = false)
    @NotBlank
    @ValidName
    private String name;

    @Column(name = "join_code", nullable = false, unique = true, length = 8)
    private String joinCode;
}
