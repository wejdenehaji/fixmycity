package tn.fixmycity.organization.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "organizations")
@Getter @Setter @NoArgsConstructor
public class Organization {
    @Id
    private Long id;
    @Column(nullable = false)
    private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, unique = true)
    private Category category;
    @Column(length = 500)
    private String description;
    private String contactEmail;
    private String contactPhone;
}
