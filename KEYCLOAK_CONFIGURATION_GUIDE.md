# Guide de Configuration Keycloak — Projet SmartCity

> **Realm officiel :** `smart-city`
> **Port local :** `8089` (`http://localhost:8089`)
> **Rôles officiels (realm roles) :** `ADMIN`, `CITIZEN`, `MUNICIPAL_AGENT`, `TECHNICIAN`

*(Ce guide remplace l'ancienne version qui utilisait `SmartCityRealm` et `ROLE_TECHNICAL_TEAM`.)*

---

## 1. Démarrer Keycloak sur le port `8089`

### Option A — Avec Docker (recommandé)

```powershell
docker run -d --name smartcity-keycloak `
  -p 8089:8080 `
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin `
  -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin `
  quay.io/keycloak/keycloak:latest `
  start-dev
```

*(Sur Keycloak < 26, les variables étaient `KEYCLOAK_ADMIN` et `KEYCLOAK_ADMIN_PASSWORD`.)*

### Option B — Sans Docker (Windows CMD + JDK 21)

```cmd
cd C:\webDistribuee\keycloak
set JAVA_HOME=C:\Program Files\Java\jdk-21.0.12
set KC_BOOTSTRAP_ADMIN_USERNAME=admin
set KC_BOOTSTRAP_ADMIN_PASSWORD=admin
bin\kc.bat start-dev --http-port=8089
```

*(Sous PowerShell, utilisez `$env:VAR="valeur"` à la place de `set VAR=valeur`. Vérifiez que `JAVA_HOME` ne se termine **pas** par `\bin`.)*

---

## 2. Importer le realm `smart-city` en 1 clic

1. Ouvrez **http://localhost:8089** et connectez-vous à la console d'administration.
2. Ouvrez le menu des realms (en haut à gauche) → **Create realm**.
3. Cliquez sur **Browse** et sélectionnez :
   `Backend/api-gateway/keycloak/smart-city-realm.json`
4. Cliquez sur **Create**.

Ce fichier importe automatiquement :
- Le realm **`smart-city`**
- Les **4 rôles de realm** : `ADMIN`, `CITIZEN`, `MUNICIPAL_AGENT`, `TECHNICIAN`
- Les clients :
  - **`smartcity-web`** (public, PKCE `S256`, redirect `http://localhost:4200/*`, audience mapper `citizen-participation`)
  - **`gateway`** (confidentiel, service account activé — aucun secret n'est stocké dans Git, Keycloak en génère un à l'import)
  - **`citizen-participation`** (client `bearerOnly` utilisé pour la validation d'audience par MS1)

*(Les exports individuels `smartcity-web.json` et `gateway.json` restent aussi disponibles dans `Backend/api-gateway/keycloak/`.)*

---

## 3. Créer vos utilisateurs de test

Aucun mot de passe n'est inclus dans le fichier d'export Git. Créez vos utilisateurs localement :

1. Dans le realm **`smart-city`**, allez dans **Users → Add user**.
2. Renseignez `Username`, `Email` (`Email verified: ON`), puis **Create**.
3. Onglet **Credentials → Set password** → choisissez un mot de passe avec **`Temporary: OFF`**.
4. Onglet **Role mapping → Assign role** → filtrez par **Filter by realm roles** et assignez un des rôles :
   - `ADMIN`
   - `CITIZEN`
   - `MUNICIPAL_AGENT`
   - `TECHNICIAN`

---

## 4. Matrice des rôles par service

| Rôle (Keycloak realm role) | API Gateway (`8087`) | MS1 `citizenPart` (`8081`) | MS2 `urban-incident` (`8082`) | MS4 `ecocity-service` (`8083`) |
|---|---|---|---|---|
| `CITIZEN` | Lecture + actions citoyennes (`POST` incidents, confirmations, réservations, demandes) | Profil personnel (`ROLE_USER`) | Signalement, support, confirmation, upload photos | Lecture seule (`GET /api/**`) |
| `MUNICIPAL_AGENT` | Lecture + gestion (`STAFF`) | Profil personnel (`ROLE_USER`) | Validation, queue agent, work orders, délais | Lecture + écriture (`POST`/`PUT`/`PATCH`) |
| `TECHNICIAN` | Lecture + `/api/interventions/**` + statut technicien | Profil personnel (`ROLE_USER`) | Interventions, progression, disponibilité | Lecture seule (`GET /api/**`) |
| `ADMIN` | Accès staff/admin (y compris `DELETE /api/ecocity/**`, queue admin) | Admin (`ROLE_ADMIN`) | Gestion complète et suppressions (`DELETE`) | Lecture, écriture et suppression (`DELETE /api/**`), `/actuator/metrics/**` |

> **Note :** `municipal-service` (`8085`), `smart-places-service` (`8086`), `smart-mobility-service` (`8088`), `event-service` (`8084`) et `relink-service` (`8090`) ne valident pas encore le JWT en interne — passez toujours par **l'API Gateway (`8087`)**.

---

## 5. Variables d'environnement utiles

| Variable | Valeur par défaut |
|---|---|
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8089/realms/smart-city` |
| `KEYCLOAK_JWK_SET_URI` | `http://localhost:8089/realms/smart-city/protocol/openid-connect/certs` |
| `KEYCLOAK_CLIENT_ID` (MS1) | `citizen-participation` |
| `KEYCLOAK_AUDIENCE` (MS1) | `citizen-participation` |

---

## 6. Vérification rapide

Ouvrez :
```text
http://localhost:8089/realms/smart-city/.well-known/openid-configuration
```

Si le serveur renvoie un JSON contenant `"issuer": "http://localhost:8089/realms/smart-city"`, Keycloak est prêt pour `api-gateway`, `citizenPart`, `urban-incident`, `ecocity-service` et `Frontend/smartcity-web`.

*(Dépannage : si `smartcity-web` affiche `Sign-in failed`, vérifiez dans **Clients → smartcity-web** que `Valid redirect URIs` = `http://localhost:4200/*` et `Web origins` = `http://localhost:4200`, puis videz le cache/sessionStorage du navigateur.)*
