package com.smartcity.urbanincident.config;

import com.smartcity.urbanincident.entity.CityAsset;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.MaintenanceCompany;
import com.smartcity.urbanincident.entity.Technician;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.repository.CityAssetRepository;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.MaintenanceCompanyRepository;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final TechnicianRepository technicianRepository;
    private final IncidentRepository incidentRepository;
    private final CityAssetRepository cityAssetRepository;
    private final MaintenanceCompanyRepository companyRepository;

    @Override
    public void run(String... args) {
        if (technicianRepository.count() == 0) {
            technicianRepository.save(new Technician(null, "Lina Ben Ali", "Roads & asphalt", "+216 20 111 001", true, "#00C2FF", com.smartcity.urbanincident.enums.DutyStatus.FREE));
            technicianRepository.save(new Technician(null, "Karim Trabelsi", "Street lighting", "+216 20 111 002", true, "#7C5CFF", com.smartcity.urbanincident.enums.DutyStatus.FREE));
            technicianRepository.save(new Technician(null, "Amine Gharbi", "Water network", "+216 20 111 003", true, "#00E0B8", com.smartcity.urbanincident.enums.DutyStatus.FREE));
            technicianRepository.save(new Technician(null, "Sara Mansour", "Waste & parks", "+216 20 111 004", true, "#FFB020", com.smartcity.urbanincident.enums.DutyStatus.FREE));
        }
        if (incidentRepository.count() == 0) {
            Incident pothole = new Incident();
            pothole.setTitle("Deep pothole on Avenue Habib Bourguiba");
            pothole.setDescription("A large crater opened near the tram crossing. Cars swerve into the bike lane.");
            pothole.setCategory(IncidentCategory.ROAD_DAMAGE);
            pothole.setLatitude(36.7992);
            pothole.setLongitude(10.1802);
            pothole.setAddress("Avenue Habib Bourguiba, Tunis");
            pothole.setCitizenId(1L);
            pothole.setCitizenName("Youssef Citizen");
            pothole.setStatus(IncidentStatus.REPORTED);
            incidentRepository.save(pothole);

            Incident light = new Incident();
            light.setTitle("Dark stretch near Belvedere Park");
            light.setDescription("Three street lights are out. The sidewalk feels unsafe after 8pm.");
            light.setCategory(IncidentCategory.STREET_LIGHT);
            light.setLatitude(36.8225);
            light.setLongitude(10.1708);
            light.setAddress("Parc du Belvédère, Tunis");
            light.setCitizenId(1L);
            light.setCitizenName("Youssef Citizen");
            light.setStatus(IncidentStatus.ACCEPTED);
            light.setPriority(Priority.HIGH);
            light.setReviewedBy("Nadia Agent");
            light.setReviewedAt(java.time.LocalDateTime.now().minusHours(5));
            light.setDeadlineAt(java.time.LocalDateTime.now().plusDays(2).minusHours(5)); // HIGH = 2 days SLA
            incidentRepository.save(light);
        }
        if (cityAssetRepository.count() == 0) {
            // Ariana pilot district for the Digital Twin (simplified geography).
            saveAsset("RD-025", "Avenue de l'Environnement", "ROAD", "Ariana", "Avenue de l'Environnement, Ariana", 36.8630, 10.1950, 850);
            saveAsset("RD-026", "Rue des Jasmins", "ROAD", "Ariana", "Rue des Jasmins, Ariana", 36.8618, 10.1938, 420);
            saveAsset("RD-027", "Avenue Taieb Mhiri", "ROAD", "Ariana", "Avenue Taieb Mhiri, Ariana", 36.8645, 10.1985, 640);
            saveAsset("SL-204", "Street light SL-204", "STREET_LIGHT", "Ariana", "Belvedere Park path, Ariana", 36.8620, 10.1960, null);
            saveAsset("SL-205", "Street light SL-205", "STREET_LIGHT", "Ariana", "Avenue de l'Environnement, Ariana", 36.8635, 10.1962, null);
            saveAsset("SCH-07", "École primaire Ariana", "SCHOOL", "Ariana", "Rue des Jasmins, Ariana", 36.8612, 10.1925, null);
            saveAsset("HOS-03", "Clinique Ariana", "HOSPITAL", "Ariana", "Avenue Taieb Mhiri, Ariana", 36.8652, 10.1995, null);
            saveAsset("BLD-12", "Immeuble Les Pins", "BUILDING", "Ariana", "Avenue de l'Environnement, Ariana", 36.8638, 10.1942, null);
        }
        if (companyRepository.count() == 0) {
            companyRepository.save(new MaintenanceCompany(null, "CMP-ELECTROTECH", "ElectroTech Tunisia", "contact@electrotech.tn", "+216 71 000 001", "ELECTRICAL", true, 4.8, 3, "APPROVED"));
            companyRepository.save(new MaintenanceCompany(null, "CMP-POWERFIX", "PowerFix Services", "hello@powerfix.tn", "+216 71 000 002", "ELECTRICAL", true, 4.6, 2, "APPROVED"));
            companyRepository.save(new MaintenanceCompany(null, "CMP-HYDRO", "HydroTravaux", "ops@hydrotravaux.tn", "+216 71 000 003", "PLUMBING", true, 4.7, 4, "APPROVED"));
            companyRepository.save(new MaintenanceCompany(null, "CMP-ROADS", "RoutePro Tunisie", "work@routepro.tn", "+216 71 000 004", "ROADWORKS", true, 4.5, 5, "APPROVED"));
        }
    }

    private void saveAsset(String code, String name, String type, String district, String address,
                           double lat, double lng, Integer lengthMeters) {
        CityAsset asset = new CityAsset();
        asset.setCode(code);
        asset.setName(name);
        asset.setType(type);
        asset.setDistrict(district);
        asset.setAddress(address);
        asset.setLatitude(lat);
        asset.setLongitude(lng);
        asset.setLengthMeters(lengthMeters);
        asset.setStatus("OPERATIONAL");
        cityAssetRepository.save(asset);
    }
}
