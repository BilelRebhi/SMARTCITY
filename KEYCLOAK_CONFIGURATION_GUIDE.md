# Guide de Configuration Keycloak - Projet SMARTCITY

## 🔐 Configuration Keycloak pour Urban Incident (MS2)

### Prérequis
- Keycloak installé et démarré sur le port 8089
- Accès à l'interface d'administration: http://localhost:8089

---

## 📋 Étape 1: Créer un Realm

1. Connectez-vous à Keycloak (admin/admin par défaut)
2. Dans le menu déroulant en haut à gauche, cliquez sur **"Create Realm"**
3. Configurez:
   - **Realm name**: `SmartCityRealm`
   - **Enabled**: ON
4. Cliquez sur **Create**

---

## 📋 Étape 2: Créer les Clients

### 2.1 Client pour API Gateway

1. Dans le realm `SmartCityRealm`, allez dans **Clients** → **Create Client**
2. Configurez:
   - **Client type**: OpenID Connect
   - **Client ID**: `gateway-client`
3. Cliquez sur **Next**
4. Configurez:
   - **Client authentication**: ON
   - **Authorization**: OFF
   - **Authentication flow**:
     - Standard flow: ON
     - Direct access grants: ON
     - Service accounts roles: ON
5. Cliquez sur **Next**
6. Configurez les URLs:
   - **Root URL**: `http://localhost:8087`
   - **Home URL**: `http://localhost:8087`
   - **Valid redirect URIs**: `http://localhost:8087/*`
   - **Valid post logout redirect URIs**: `http://localhost:8087/*`
   - **Web origins**: `*`
7. Cliquez sur **Save**

8. **Récupérer le Client Secret**:
   - Allez dans l'onglet **Credentials**
   - Copiez la valeur de **Client Secret** (vous en aurez besoin plus tard)

### 2.2 Client pour Urban Incident Service

1. Créez un nouveau client
2. Configurez:
   - **Client type**: OpenID Connect
   - **Client ID**: `urban-incident-service`
3. Cliquez sur **Next**
4. Configurez:
   - **Client authentication**: ON
   - **Authorization**: OFF
   - **Authentication flow**:
     - Standard flow: ON
     - Direct access grants: ON
     - Service accounts roles: ON
5. Cliquez sur **Next**
6. Configurez les URLs:
   - **Root URL**: `http://localhost:8082`
   - **Home URL**: `http://localhost:8082`
   - **Valid redirect URIs**: `http://localhost:8082/*`
   - **Valid post logout redirect URIs**: `http://localhost:8082/*`
   - **Web origins**: `*`
7. Cliquez sur **Save**

8. **Récupérer le Client Secret**:
   - Allez dans l'onglet **Credentials**
   - Copiez la valeur de **Client Secret**

---

## 📋 Étape 3: Créer les Rôles

### 3.1 Rôles du Client urban-incident-service

1. Dans **Clients**, sélectionnez `urban-incident-service`
2. Allez dans l'onglet **Roles**
3. Cliquez sur **Create role**
4. Créez les rôles suivants:
   - **Role name**: `ROLE_ADMIN`
     - Description: Administrator role for urban incident management
   - **Role name**: `ROLE_CITIZEN`
     - Description: Citizen role for incident reporting
   - **Role name**: `ROLE_MUNICIPAL_AGENT`
     - Description: Municipal agent role for incident management
   - **Role name**: `ROLE_TECHNICAL_TEAM`
     - Description: Technical team role for interventions

---

## 📋 Étape 4: Créer les Utilisateurs

### 4.1 Utilisateur Admin

1. Allez dans **Users** → **Add user**
2. Configurez:
   - **Username**: `admin`
   - **Email**: `admin@smartcity.com`
   - **First name**: `Admin`
   - **Last name**: `SmartCity`
   - **Email verified**: ON
   - **Enabled**: ON
3. Cliquez sur **Create**

4. **Définir le mot de passe**:
   - Allez dans l'onglet **Credentials**
   - Cliquez sur **Set password**
   - Configurez:
     - **Password**: `admin123`
     - **Password confirmation**: `admin123`
     - **Temporary**: OFF
   - Cliquez sur **Save**

5. **Attribuer les rôles**:
   - Allez dans l'onglet **Role mapping**
   - Cliquez sur **Assign role**
   - Filtrez par **Filter by clients**
   - Sélectionnez `urban-incident-service`
   - Cochez `ROLE_ADMIN`
   - Cliquez sur **Assign**

### 4.2 Utilisateur Citoyen

1. Créez un nouvel utilisateur:
   - **Username**: `citoyen1`
   - **Email**: `citoyen1@smartcity.com`
   - **First name**: `Mohamed`
   - **Last name**: `Citizen`
   - **Email verified**: ON
   - **Enabled**: ON

2. **Définir le mot de passe**:
   - Password: `citoyen123`
   - **Temporary**: OFF

3. **Attribuer le rôle**:
   - Rôle: `ROLE_CITIZEN` (urban-incident-service)

### 4.3 Utilisateur Agent Municipal

1. Créez un nouvel utilisateur:
   - **Username**: `agent1`
   - **Email**: `agent1@smartcity.com`
   - **First name**: `Sara`
   - **Last name**: `Agent`
   - **Email verified**: ON
   - **Enabled**: ON

2. **Définir le mot de passe**:
   - Password: `agent123`
   - **Temporary**: OFF

3. **Attribuer le rôle**:
   - Rôle: `ROLE_MUNICIPAL_AGENT` (urban-incident-service)

---

## 📋 Étape 5: Récupérer l'URL du Token Endpoint

1. Dans **Realm Settings** → **General**
2. Cliquez sur **OpenID Endpoint Configuration**
3. Copiez l'URL complète qui s'affiche
4. Cherchez la propriété `"token_endpoint"` dans le JSON
5. Exemple: `http://localhost:8089/realms/SmartCityRealm/protocol/openid-connect/token`

---

## 🧪 Tester l'authentification avec Postman

### Test 1: Obtenir un Token avec Client Credentials

1. Ouvrez Postman
2. Créez une nouvelle requête POST
3. URL: `http://localhost:8089/realms/SmartCityRealm/protocol/openid-connect/token`
4. Dans l'onglet **Authorization**:
   - Type: **OAuth 2.0**
   - Configure New Token:
     - **Token Name**: `UrbanIncidentToken`
     - **Grant Type**: `Client Credentials`
     - **Access Token URL**: `http://localhost:8089/realms/SmartCityRealm/protocol/openid-connect/token`
     - **Client ID**: `urban-incident-service`
     - **Client Secret**: [votre client secret récupéré]
     - **Scope**: (laisser vide)
     - **Client Authentication**: `Send as Basic Auth header`
5. Cliquez sur **Get New Access Token**
6. Cliquez sur **Use Token**

### Test 2: Obtenir un Token avec Password Grant (utilisateur)

1. Nouvelle requête POST
2. URL: `http://localhost:8089/realms/SmartCityRealm/protocol/openid-connect/token`
3. Dans l'onglet **Body** → **x-www-form-urlencoded**:
   - `grant_type`: `password`
   - `client_id`: `urban-incident-service`
   - `client_secret`: [votre client secret]
   - `username`: `admin`
   - `password`: `admin123`
   - `scope`: `openid`
4. Send

Réponse attendue:
```json
{
  "access_token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "expires_in": 300,
  "refresh_expires_in": 1800,
  "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "token_type": "Bearer",
  "not-before-policy": 0,
  "session_state": "...",
  "scope": "openid profile email"
}
```

---

## 🔧 Configuration API Gateway avec Keycloak

### 1. Ajouter les dépendances dans `api-gateway/pom.xml`

```xml
<!-- Spring Boot WebFlux (déjà présent) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- Spring Security OAuth2 Resource Server -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
```

### 2. Créer `SecurityConfig.java` dans l'API Gateway

```java
package com.awd.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers("/eureka/**").permitAll()
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(Customizer.withDefaults())
                )
                .build();
    }
}
```

### 3. Ajouter dans `api-gateway/src/main/resources/application.properties`

```properties
# Keycloak OAuth2 Configuration
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8089/realms/SmartCityRealm
```

---

## ✅ Vérification finale

### Checklist:
- [ ] Realm `SmartCityRealm` créé
- [ ] Client `gateway-client` configuré
- [ ] Client `urban-incident-service` configuré
- [ ] Rôles créés (ROLE_ADMIN, ROLE_CITIZEN, ROLE_MUNICIPAL_AGENT, ROLE_TECHNICAL_TEAM)
- [ ] Utilisateurs créés avec mots de passe
- [ ] Token obtenu avec succès dans Postman
- [ ] Configuration ajoutée dans urban-incident
- [ ] Configuration ajoutée dans api-gateway

---

## 🔗 URLs importantes

- **Keycloak Admin Console**: http://localhost:8089
- **Realm OpenID Configuration**: http://localhost:8089/realms/SmartCityRealm/.well-known/openid-configuration
- **Token Endpoint**: http://localhost:8089/realms/SmartCityRealm/protocol/openid-connect/token
- **API Gateway**: http://localhost:8087
- **Urban Incident Service**: http://localhost:8082
- **Eureka Dashboard**: http://localhost:8761

---

## 📝 Notes importantes

1. **Ports utilisés**:
   - Keycloak: 8089
   - Eureka: 8761
   - API Gateway: 8087
   - Urban Incident: 8082
   - RabbitMQ: 5672 (AMQP) + 15672 (Management)

2. **Pour tester un endpoint sécurisé**:
   ```
   GET http://localhost:8087/api/incidents
   Header: Authorization: Bearer [votre_token]
   ```

3. **Le token JWT contient**:
   - Les rôles de l'utilisateur
   - Les informations d'identité
   - La durée de validité (5 minutes par défaut)

4. **Refresh Token**:
   - Utilisez le refresh_token pour obtenir un nouveau access_token sans ré-authentification
