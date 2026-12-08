package tn.fixmycity.organization.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.fixmycity.organization.model.Category;
import tn.fixmycity.organization.model.Organization;
import tn.fixmycity.organization.model.Technician;
import tn.fixmycity.organization.repo.OrganizationRepository;
import tn.fixmycity.organization.repo.TechnicianRepository;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {
    private final OrganizationRepository organizations;
    private final TechnicianRepository technicians;

    @Override
    public void run(String... args) {
        if (organizations.count() == 0) {
            org(1, "STEG", Category.ELECTRICITY, "Electricity and gas.", "reclamations@steg.demo.tn", "+216 71 000 001");
            org(2, "SONEDE", Category.WATER, "Water supply.", "reclamations@sonede.demo.tn", "+216 71 000 002");
            org(3, "Tunisie Telecom", Category.INTERNET, "Fixed internet.", "support@tunisietelecom.demo.tn", "+216 71 000 003");
            org(4, "Ooredoo Tunisie", Category.TELECOM, "Mobile coverage.", "support@ooredoo.demo.tn", "+216 71 000 004");
            org(5, "Municipal Services", Category.MUNICIPAL, "Roads, lighting, waste.", "contact@commune.demo.tn", "+216 71 000 005");
        }
        if (technicians.count() == 0) {
            tech(10L, "Mohamed Gharbi", "+216 20 000 010", 3L);
            tech(11L, "Karim Ben Salah", "+216 20 000 011", 1L);
        }
    }

    private void org(long id, String name, Category c, String desc, String email, String phone) {
        Organization o = new Organization();
        o.setId(id); o.setName(name); o.setCategory(c); o.setDescription(desc); o.setContactEmail(email); o.setContactPhone(phone);
        organizations.save(o);
    }

    private void tech(Long userId, String name, String phone, Long orgId) {
        Technician t = new Technician();
        t.setUserId(userId); t.setFullName(name); t.setPhone(phone); t.setOrganizationId(orgId);
        technicians.save(t);
    }
}
