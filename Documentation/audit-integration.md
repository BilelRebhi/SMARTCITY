# SmartCity — audit avant intégration du 17 décembre 2026

## Point de départ

Branche locale integration-smartcity, créée sur citizen_participation (a7c5b2d). Le dossier de travail contient en plus les 48 fichiers locaux modifiés ou nouveaux. Ils restent hors commit. Aucun envoi distant. Pour retrouver cet état, conserver ensemble le commit de base et la sauvegarde locale des 48 fichiers. Les bases PostgreSQL, le realm Keycloak, les fichiers ignorés par Git et les dépendances installées ne font pas partie de cette sauvegarde.

Le fichier comparaison-branches.csv recense les 15 branches distantes et trois références locales. Chemins compte les fichiers modifiés entre la base commune et la branche examinée. Communs compte les chemins également présents dans les 48 fichiers locaux. Ces recouvrements indiquent où relire les changements. Seule une fusion d’essai permettrait de mesurer les conflits Git. Audit statique des sources, sans validation fonctionnelle des branches candidates.

## Sources conseillées

| Module | Source | Décision et points de contrôle |
|---|---|---|
| Citizen Participation | Copie locale | Garder Keycloak, la lecture des quatre Realm Roles, la vérification du propriétaire par sub et le client Eureka citizenPart. Prévoir une page profil. |
| Events | Copie locale | Conserver le backend 8084 et les pages Angular. Le dossier Backend/event-service est absent de origin/main. Remplacer la saisie du studentId par une identité issue du compte connecté. |
| Municipal | origin/feature/backend-frontend d39158c | Comparer le portail citoyen, le bureau de validation et les statistiques. Les documents, rendez-vous et notifications exigent aussi la mise à niveau du backend et des règles d’accès. Garder le port 8085. |
| Urban Incident | Backend/urban-incident local et interface de origin/main dc911ea | Garder une seule API sur 8082. Comparer les 71 fichiers dans src/app/features/urban-incident avec leur variante mobilité. Écarter les comptes de démonstration et leur intercepteur. Vérifier Incident.java et MobilityEvents.java avant de connecter la mobilité. |
| Smart Mobility | origin/smart-mobility 7b0c600 | Reprendre les cartes Leaflet, les trajets et les vues pertinentes dans le projet Angular commun. Remplacer la sélection de profil et le stockage local par les rôles Keycloak. Prévoir smart_mobility_db et vérifier la découverte Eureka. |
| EcoCity | origin/feature/ms4-ecocity 3e13cf6 | Six contrôleurs et une application Angular distincte avec modèles et services. Vérifier PostGIS, RabbitMQ et le contrat Feign. Adapter citizen-service à citizenPart et valider les chemins. Prévoir le routage des six familles API (zones, stations, relevés, alertes, seuils, signalements). |
| Smart Places | Copie locale, port 8086 | Les six fichiers nommés Controller ne présentent pas de mappings REST Spring dans la version examinée. Définir les contrats de réservation et de disponibilité avant de construire les pages. |

## Ordre de travail proposé

1. Conserver le projet Angular campusverse-web existant et créer une navigation commune par rôle. Garder un seul adaptateur Keycloak, un intercepteur et un proxy vers 8087. Protéger les comptes sans rôle. Isoler les modifications de structure des changements métier.
2. Importer une première fonctionnalité Urban Incident en lecture seule sur le backend existant. Contrôler la connexion, la carte et la navigation. Ajouter les autres pages par rôle après validation.
3. Intégrer Municipal puis Smart Mobility. Réserver 8088 à Mobility si disponible. Sa configuration source utilise 8083, déjà utilisé par EcoCity. Ne pas démarrer les deux variantes Urban Incident qui utilisent 8082.
4. Porter EcoCity sur 8083. Sa branche utilise 8084, déjà utilisé par Events. Conserver Events et compléter Smart Places séparément.
5. Pour chaque lot, tester les appels sans jeton (401), les rôles non autorisés (403), la propriété des données et les appels directs aux services. Tester ensuite les quatre comptes dans Angular. Vérifier la compilation, les tests et Eureka avant chaque commit.
6. Avant publication, retirer les secrets des paramètres versionnés, vérifier les fichiers non suivis et exclure les réglages privés. Ne jamais publier la sauvegarde locale.

## Limites

Les écrans des branches candidates peuvent utiliser des données simulées. Aucun service, port ou compte n’a été reconfiguré pendant cet audit. Les deux copies Angular déjà lancées restent indépendantes. La branche d’intégration ne contient encore aucune fusion.
