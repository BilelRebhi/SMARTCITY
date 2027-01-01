package com.campusverse.smartmobility.service;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Entity
class MobilityIssue {
    @Id @GeneratedValue Long id;
    String reporter, kind, location, road, priority, state, technician;
    @Column(length=1500) String description;
    @Column(length=1500) String note;
    Long roadId;
    Long reportPhoto, beforePhoto, afterPhoto;
    Double lat, lon;
    Instant updated;
}

interface IssueStore extends JpaRepository<MobilityIssue,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from MobilityIssue i where i.id = :id")
    Optional<MobilityIssue> locked(@Param("id") Long id);
    List<MobilityIssue> findByStateIn(Collection<String> states);
}

@RestController
@RequestMapping("/api/reports")
@Transactional
public class IssueController {
    private final IssueStore store;
    private final PhotoStore photos;
    private final RoadSegmentService roads;
    private final JwtDecoder decoder;
    private final List<String> roster;

    public IssueController(IssueStore store, PhotoStore photos, RoadSegmentService roads,
            @Value("${KEYCLOAK_ISSUER_URI:http://localhost:8089/realms/smart-city}") String issuer,
            @Value("${MOBILITY_TECHNICIANS:technicien}") List<String> roster) {
        this.store=store;
        this.photos=photos;
        this.roads=roads;
        this.roster=roster;
        var jwt=NimbusJwtDecoder.withJwkSetUri(issuer+"/protocol/openid-connect/certs").build();
        jwt.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        decoder=jwt;
    }

    private Jwt require(String header,String role) {
        if (!header.startsWith("Bearer ")) throw new ResponseStatusException(UNAUTHORIZED);
        try {
            var jwt=decoder.decode(header.substring(7));
            if (!(jwt.getClaims().get("realm_access") instanceof Map<?,?> realm)
                || !(realm.get("roles") instanceof List<?> roles) || !roles.contains(role)
                || jwt.getSubject()==null) throw new ResponseStatusException(FORBIDDEN);
            return jwt;
        } catch (JwtException e) { throw new ResponseStatusException(UNAUTHORIZED); }
    }

    record Input(String issueType,String description,String location,Long roadSegmentId,Double lat,Double lon,byte[] photo) {}
    record Action(String state,String priority,String technician,String note,byte[] photo) {}
    record View(Long id,String kind,String state,String priority,String road,Long roadId,String location,
                String description,Double lat,Double lon,String technician,String note,Instant updated,boolean mine,Long reportPhoto,Long beforePhoto,Long afterPhoto) {}
    private View view(MobilityIssue i,Jwt jwt,boolean staff) {
        boolean mine=i.reporter.equals(jwt.getSubject());
        boolean details=staff || mine;
        return new View(i.id,i.kind,i.state,i.priority,i.road,i.roadId,details?i.location:null,
            details?i.description:null,details?i.lat:null,details?i.lon:null,staff?i.technician:null,
            staff || (mine && i.state.equals("REJECTED"))?i.note:null,i.updated,mine,
            details?i.reportPhoto:null,staff?i.beforePhoto:null,staff?i.afterPhoto:null);
    }
    private static void check(boolean ok) { if (!ok) throw new ResponseStatusException(BAD_REQUEST); }
    private static boolean text(String s,int max) { return s!=null && !s.isBlank() && s.length()<=max; }

    private Long savePhoto(byte[] data) {
        return data==null ? null : photos.save(IssuePhoto.from(data)).id;
    }

    @GetMapping(value="/{id}/photos/{photoId}", produces="image/jpeg")
    public org.springframework.http.ResponseEntity<byte[]> photo(
            @RequestHeader("Authorization") String auth, @PathVariable("id") Long id,
            @PathVariable("photoId") Long photoId, @RequestParam("role") String role) {
        var jwt=require(auth,role);
        var i=store.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        boolean allowed=switch(role) {
            case "CITIZEN" -> i.reporter.equals(jwt.getSubject()) && photoId.equals(i.reportPhoto);
            case "TECHNICIAN" -> i.technician!=null && i.technician.equals(jwt.getClaimAsString("preferred_username"));
            case "MUNICIPAL_AGENT" -> true;
            default -> false;
        };
        if (!allowed) throw new ResponseStatusException(FORBIDDEN);
        if (!photoId.equals(i.reportPhoto) && !photoId.equals(i.beforePhoto) && !photoId.equals(i.afterPhoto))
            throw new ResponseStatusException(NOT_FOUND);
        var image=photos.findById(photoId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        return org.springframework.http.ResponseEntity.ok().header("Cache-Control","private, no-store")
            .header("X-Content-Type-Options","nosniff").body(image.content);
    }

    @PostMapping
    public View create(@RequestHeader("Authorization") String auth,@RequestBody Input data) {
        var jwt=require(auth,"CITIZEN");
        check(data.issueType!=null && Set.of("TRAFFIC_JAM","BUS_DELAY","ROAD_BLOCKED","ACCIDENT","ACCESSIBILITY","OTHER").contains(data.issueType));
        check(text(data.description,1500) && (data.location==null || data.location.length()<=255));
        check((data.lat==null && data.lon==null) || (data.lat!=null && data.lon!=null && Math.abs(data.lat)<=90 && Math.abs(data.lon)<=180));
        check(data.lat!=null || data.roadSegmentId!=null || text(data.location,255));
        var i=new MobilityIssue();
        i.reporter=jwt.getSubject(); i.kind=data.issueType; i.description=data.description.strip();
        i.location=data.location; i.lat=data.lat; i.lon=data.lon; i.roadId=data.roadSegmentId;
        if(i.roadId!=null) i.road=roads.findById(i.roadId).getName();
        i.priority=Set.of("ACCIDENT","ROAD_BLOCKED").contains(i.kind)?"CRITICAL":"NORMAL";
        i.reportPhoto=savePhoto(data.photo);
        i.state="PENDING"; i.updated=Instant.now();
        return view(store.save(i),jwt,false);
    }

    @GetMapping("/roster")
    public List<String> roster(@RequestHeader("Authorization") String auth) {
        require(auth,"MUNICIPAL_AGENT");
        return roster;
    }

    @GetMapping
    public List<View> list(@RequestHeader("Authorization") String auth,@RequestParam("role") String role) {
        check(Set.of("CITIZEN","MUNICIPAL_AGENT","TECHNICIAN").contains(role));
        var jwt=require(auth,role);
        return store.findAll().stream().filter(i -> switch(role) {
            case "CITIZEN" -> i.reporter.equals(jwt.getSubject()) || Set.of("ASSIGNED","IN_PROGRESS","RESOLVED").contains(i.state);
            case "TECHNICIAN" -> i.technician!=null && i.technician.equals(jwt.getClaimAsString("preferred_username"));
            default -> true;
        }).map(i -> view(i,jwt,!role.equals("CITIZEN"))).toList();
    }

    private MobilityIssue load(Long id) {
        return store.locked(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
    }

    @PostMapping("/{id}/review")
    public View review(@RequestHeader("Authorization") String auth,@PathVariable("id") Long id,@RequestBody Action a) {
        var jwt=require(auth,"MUNICIPAL_AGENT");
        check(a.photo==null);
        var i=load(id);
        if(!i.state.equals("PENDING")) throw new ResponseStatusException(CONFLICT);
        if("REJECTED".equals(a.state)) {
            check(text(a.note,1500)); i.note=a.note;
        } else {
            check("ASSIGNED".equals(a.state) && a.technician!=null && roster.contains(a.technician));
            check("NORMAL".equals(a.priority) || "CRITICAL".equals(a.priority));
            i.technician=a.technician; i.priority=a.priority;
        }
        i.state=a.state; i.updated=Instant.now();
        return view(i,jwt,true);
    }

    @PostMapping("/{id}/work")
    public View work(@RequestHeader("Authorization") String auth,@PathVariable("id") Long id,@RequestBody Action a) {
        var jwt=require(auth,"TECHNICIAN");
        var i=load(id);
        if(i.technician==null || !i.technician.equals(jwt.getClaimAsString("preferred_username")))
            throw new ResponseStatusException(FORBIDDEN);
        if(i.state.equals("ASSIGNED") && "IN_PROGRESS".equals(a.state)) {
            i.beforePhoto=savePhoto(a.photo);
            i.state=a.state;
        } else if(i.state.equals("IN_PROGRESS") && "RESOLVED".equals(a.state)) {
            check(text(a.note,1500)); i.note=a.note; i.state=a.state;
            i.afterPhoto=savePhoto(a.photo);
        } else throw new ResponseStatusException(CONFLICT);
        i.updated=Instant.now();
        return view(i,jwt,true);
    }
}
