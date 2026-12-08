package tn.fixmycity.organization.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "technicians", indexes = @Index(columnList = "organizationId"))
@Getter @Setter @NoArgsConstructor
public class Technician {
    @Id
    private Long userId;
    @Column(nullable = false)
    private String fullName;
    private String phone;
    @Column(nullable = false)
    private Long organizationId;
}
