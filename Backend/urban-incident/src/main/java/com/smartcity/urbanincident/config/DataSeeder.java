package com.smartcity.urbanincident.config;

import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.entity.Technician;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.enums.IncidentStatus;
import com.smartcity.urbanincident.enums.Priority;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final TechnicianRepository technicianRepository;
    private final IncidentRepository incidentRepository;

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
    }
}
