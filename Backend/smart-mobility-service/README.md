# Smart Mobility en développement

Depuis le Backend de SMARTCITY-integration, avec Java 21, Maven et Eureka sur 8761.

1. Démarrer RabbitMQ sur 127.0.0.1:5672. Sur ce poste, le script local start-smartcity.ps1 se trouve dans %LOCALAPPDATA%\SmartCity-Rabbit-dev. Il utilise les archives Windows portables de RabbitMQ 4.4.2 et Erlang 28.5.0.10.
2. Démarrer smart-mobility-service. Le profil par défaut dev utilise H2 en mémoire et le port 8088. Les données de cette instance sont perdues au redémarrage.
3. Utiliser les versions de urban-incident et api-gateway de cette copie pour disposer du producteur RabbitMQ et de la route sécurisée. Ne pas démarrer deux instances sur le même port. L'arrêt d'Urban Incident efface sa base H2 en mémoire.
4. Vérifier GET http://localhost:8088/actuator/health et Eureka. Avec un JWT SmartCity valide, appeler GET http://localhost:8087/api/mobility/roads. La Gateway réécrit /api/mobility/roads en /api/roads. Les autres ressources sont places, traffic, feedbacks, routes et navigation. Le frontend séparé de démonstration sur 4201 conserve son ancien proxy.

## Test RabbitMQ facultatif

Utiliser un broker de test vide et ne pas lancer le consommateur habituel pendant le test. Démarrer une instance jetable Urban Incident avec --server.address=127.0.0.1 --server.port=18082 --eureka.client.enabled=false. Depuis Backend, lancer la commande suivante.

    mvn -f smart-mobility-service/pom.xml test -Dtest=IncidentRabbitTest -Dmobility.smoke=true

Le test signale un dommage routier, vérifie ses coordonnées dans H2 côté Mobility, passe le signalement à RESOLVED et contrôle son retrait. Arrêter ensuite l'instance jetable. Les messages passent par mobility.incidents. En cas de panne du broker, le producteur journalise les échecs sans mécanisme de reprise. La file ne reconstruit pas les données déjà consommées après redémarrage H2.
