package eu.bylucas.family_recipes.family.models;

import java.util.UUID;

import eu.bylucas.family_recipes.users.models.UserEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "family_user")
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class FamilyUserEntity {
    @Id @GeneratedValue private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @ToString.Exclude
    @JoinColumn(name = "family_id", nullable = false, referencedColumnName = "id")
    private FamilyEntity family;

    @ManyToOne(fetch = FetchType.LAZY)
    @ToString.Exclude
    @JoinColumn(name = "user_id",nullable = false, referencedColumnName = "id")
    private UserEntity user;
}
