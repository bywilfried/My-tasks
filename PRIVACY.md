# My Tasks — Privacy policy / Politique de confidentialité

This notice concerns the official Android Tasks fork distributed by by Wilfried (Generic release variant). It does not describe the separate upstream apps or their server policies.

## English

### Local data and permissions

- Tasks, titles, notes, subtasks, lists, tags, reminders, saved places, settings and attachments used by the app may contain personal information. Local tasks can be managed without a synchronization account.
- Notifications and alarms are used for reminders. Calendar and location permissions enable associated features; background location is used where location-based reminders are enabled. The app may access files, photos or other content selected by the user.
- Widgets can display task content on the home screen. Consider who can see your device.

### Optional synchronization and network features

- When a synchronization account is configured, relevant task/list data and authentication information are exchanged with the selected provider (for example a CalDAV server, or supported Google Tasks, Microsoft or Tasks.org services). The provider's own privacy terms, retention and deletion controls apply. Local-only tasks do not require synchronization.
- When using map/address lookup, selected coordinates and location queries can be sent to a map or reverse-geocoding provider (the reviewed source includes Nominatim and Mapbox implementations). The selected provider can receive normal connection metadata and the application's request information.
- The app inherits other network features, such as checking a project news feed. Optional providers and services may change with the version and configuration.
- The official Generic build workflow uses `assembleGenericRelease`. The reviewed Generic implementation has Firebase analytics disabled and writes reporting events or exceptions to local logs. This is not a guarantee of zero network traffic or a claim about the Google Play variant, upstream services or other third-party dependencies.

### Backups and diagnostics

- Selected backups and exports may contain private task and configuration data. Protect exported files and choose storage destinations carefully.
- The reviewed Android backup agent supports system backup when enabled by the app's Android backup setting; Android's backup destination depends on device/account settings.
- Diagnostic information or logs may contain task-related or technical details. Review exported logs before sharing them with anyone.

### Your controls and contact

Manage permissions, synchronized accounts and backups in the app and Android settings. Remove local tasks and clear app storage as needed. This does not necessarily delete remote copies or exported backups; use the relevant service's deletion controls and remove unwanted backup files separately.

For questions about this fork, use [GitHub Issues](https://github.com/bywilfried/My-tasks/issues). Do not disclose private tasks, credentials, locations or unreviewed logs in public issues.

## Français

### Données locales et autorisations

- Les tâches, titres, notes, sous-tâches, listes, étiquettes, rappels, lieux, réglages et pièces jointes peuvent contenir des informations personnelles. Les tâches locales peuvent être gérées sans compte de synchronisation.
- Les notifications et alarmes servent aux rappels. Les autorisations d'agenda et de localisation permettent les fonctions associées ; la localisation en arrière-plan peut être utilisée pour les rappels géolocalisés. L'application peut accéder aux fichiers, photos ou autres contenus sélectionnés par l'utilisateur.
- Les widgets peuvent afficher des informations de tâches sur l'écran d'accueil. Tenez compte des personnes pouvant voir l'appareil.

### Synchronisation et fonctions réseau facultatives

- Lorsqu'un compte est configuré, les informations de tâches/listes concernées et les données d'authentification sont échangées avec le fournisseur sélectionné (par exemple un serveur CalDAV, ou les services compatibles Google Tasks, Microsoft ou Tasks.org). Les conditions, durées de conservation et commandes de suppression du fournisseur s'appliquent. Les tâches locales ne nécessitent aucune synchronisation.
- Lors d'une recherche cartographique ou d'adresse, des coordonnées et requêtes de localisation peuvent être transmises à un fournisseur de cartographie ou de géocodage inversé (le code examiné contient les implémentations Nominatim et Mapbox). Le fournisseur peut recevoir les métadonnées de connexion et de requête usuelles.
- L'application hérite d'autres fonctions réseau, comme la consultation d'un flux d'actualités du projet. Les services utilisés peuvent évoluer selon la version et la configuration.
- Le workflow officiel construit la variante Generic avec `assembleGenericRelease`. Dans le code Generic examiné, Firebase Analytics est désactivé et les événements de rapport ou exceptions sont écrits dans les journaux locaux. Cela ne garantit pas l'absence de tout trafic réseau et ne concerne pas la variante Google Play, les services upstream ou les autres dépendances tierces.

### Sauvegardes et diagnostics

- Les sauvegardes et exports choisis peuvent contenir des données personnelles et des réglages. Protégez les fichiers et choisissez attentivement leur destination.
- L'agent Android de sauvegarde examiné utilise la sauvegarde système si cette option est activée dans les réglages de l'application ; la destination dépend des réglages de l'appareil et du compte.
- Les diagnostics ou journaux peuvent contenir des informations liées aux tâches ou des détails techniques. Relisez-les avant de les partager.

### Contrôles et contact

Gérez les autorisations, comptes et sauvegardes dans l'application et Android. Supprimez les tâches locales ou effacez le stockage de l'application si nécessaire. Cela n'efface pas nécessairement les copies distantes ni les exports : utilisez les commandes du fournisseur et supprimez séparément les fichiers de sauvegarde inutiles.

Questions sur ce fork : [GitHub Issues](https://github.com/bywilfried/My-tasks/issues). Ne publiez pas de tâches privées, identifiants, lieux ou journaux non vérifiés.

This notice is based on source review; it is not an exhaustive device or network audit. / Cette notice repose sur une lecture du code ; elle ne constitue pas un audit exhaustif sur appareil ou du réseau.
