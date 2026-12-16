# Explications du code et préparation de l'oral

Ce fichier explique notre code de l'étape 2, classe par classe, et prépare l'oral du 16/12.
On le complète après chaque classe terminée.

Répartition de l'étape 2 : la hotte et le réfrigérateur d'un côté, la machine à café de l'autre.
L'aspirateur n'a pas de simulateur à l'étape 2.

---

## 1. L'étape 2 en trois phrases

- L'étape 2 est une **simulation MIL** (*model-in-the-loop*) : on simule seulement des modèles DEVS, sans les composants BCM de l'étape 1.
- Chaque appareil a un **modèle de puissance** qui calcule le courant qu'il consomme, selon des **événements** (allumer, changer de vitesse, éteindre…).
- Un **compteur** additionne les courants de tous les appareils dans une **simulation globale**.

## 2. La hotte en simulation : le schéma

```
 Lanceur du test (RunHotteUnitaryMILSimulation)
   construit la boîte, donne le scénario, lance la simulation
        │
 ┌──────┴──────────── HotteCoupledModel ─────────────────────┐
 │                                                           │
 │  HotteUnitTesterModel ──événements──►  HotteElectricityModel ──► currentIntensity (A)
 │  (scénario fixe)       SwitchOnHotte    (calcule le courant          │
 │                        SetModeHotte      et l'énergie en kWh)        ▼
 │                        SwitchOffHotte                       plus tard : le compteur
 └───────────────────────────────────────────────────────────┘
```

- Le testeur ne connaît pas le modèle de puissance : il **émet des événements**, et c'est le moteur de simulation qui les achemine.
- Le modèle de puissance **ne change jamais d'état tout seul** : il réagit seulement aux événements.

Le schéma suit exactement celui du sèche-cheveux fourni (paquetage `hairdryer.mil`).

## 3. Classe par classe

### HotteOperationI — fait

- **Rôle :** la liste des opérations que les événements peuvent appeler sur le modèle de puissance : `turnOn`, `turnOff`, `setMode`.
- **Pourquoi une interface :** les événements appellent ces méthodes sans connaître la classe concrète du modèle. On pourrait changer de modèle de puissance sans toucher aux événements.
- **Choix :** `setMode(HotteMode, Time)` remplace `setHigh` et `setLow` du sèche-cheveux, parce que la hotte a 4 vitesses. Le temps est en dernier, comme `setCurrentHeatingPower(power, t)` du radiateur.
- **Exemple suivi :** `HairDryerOperationI`.

### AbstractHotteEvent — fait

- **Rôle :** la classe mère de tous les événements de la hotte.
- **Pourquoi elle hérite de `ES_Event` et pas de `Event` :**
  1. Le futur utilisateur au hasard (`HotteSimpleUserModel`) est un `AtomicES_Model`. Il planifie ses événements avec `scheduleEvent(ES_EventI event)` : un simple `Event` n'est pas accepté. `ES_Event` hérite de `Event` et implante `ES_EventI`, donc il marche partout.
  2. Elle donne un **type commun** aux événements de la hotte. Le modèle de puissance vérifie `ce instanceof AbstractHotteEvent` avant d'exécuter un événement reçu.
- **Exemple suivi :** `AbstractHairDryerEvent`.

### SetModeHotte — fait

- **Rôle :** l'événement qui change la vitesse. Il **transporte** la vitesse choisie.
- **Deux parties :**
  - `SetModeHotte` hérite de `AbstractHotteEvent` : c'est **l'événement**.
  - Sa classe interne `ModeValue` implante `EventInformationI` et garde un `HotteMode` : c'est **le contenu** transporté. Le champ est `final` : la vitesse ne change plus une fois l'événement créé.
- **Pourquoi un seul événement :** un événement par vitesse ferait 4 classes presque identiques. Un seul événement avec la vitesse en contenu suffit.
- **Pourquoi pas `implements HeaterEventI` comme `SetPowerHeater` :** `HeaterEventI` est une interface vide qui donne un type commun aux événements du radiateur. Pour la hotte, ce type commun est déjà donné par `AbstractHotteEvent`.
- **Pourquoi il hérite de `AbstractHotteEvent` alors que `SetPowerHeater` hérite de `Event` :** le radiateur n'a pas d'utilisateur au hasard, seulement un testeur à scénario, qui peut émettre de simples `Event`. La hotte aura un utilisateur au hasard, donc ses événements doivent être des `ES_Event`.
- **`executeOn(model)` :** l'événement fait un cast du modèle vers `HotteOperationI`, puis appelle `setMode(vitesse, instant de l'événement)`. Il ne connaît pas la classe concrète du modèle de puissance. Il ne vérifie pas que la hotte est allumée : c'est le `setMode` du modèle qui le fera.
- **`hasPriorityOver` :** si `SetModeHotte` et `SwitchOffHotte` arrivent au même instant, on change d'abord de vitesse, puis on éteint.
- **Exemple suivi :** `SetPowerHeater` (radiateur), pour le contenu transporté.

### SwitchOnHotte et SwitchOffHotte — faits

- **Rôle :** allumer et éteindre la hotte.
- **Pas de contenu :** le constructeur appelle `super(t, null)`. Allumer ou éteindre n'a besoin d'aucune information en plus.
- **`executeOn` :** comme `SetModeHotte`, un cast vers `HotteOperationI`, puis `turnOn(t)` ou `turnOff(t)`.
- **Les priorités quand plusieurs événements arrivent au même instant :**
  - `SwitchOnHotte` renvoie `true` : allumer passe **avant tout**, sinon on changerait la vitesse d'une hotte éteinte.
  - `SwitchOffHotte` renvoie `false` : éteindre passe **après tout**, sinon on changerait la vitesse d'une hotte déjà éteinte.
  - `SetModeHotte` ne passe que devant `SwitchOffHotte`.
  - Ordre obtenu : allumer, puis changer de vitesse, puis éteindre.
- **Exemple suivi :** `SwitchOnHairDryer`, `SwitchOffHairDryer`.

### HotteSimulationConfigurationI — fait

- **Rôle :** fixer l'unité de temps de la simulation (`TimeUnit.HOURS`) et vérifier au démarrage que les unités sont cohérentes.
- **Ce que `staticInvariants()` vérifie :**
  - le compteur compte en ampères et en volts, avec une tension de 220 V ;
  - la hotte donne sa puissance en watts, avec la même unité de tension et la même tension que le compteur.
- **Pourquoi :** le modèle de puissance calcule I = P / U. Si une unité changeait, le courant serait faux **sans aucune erreur**. La vérification arrête le programme tout de suite au lieu de donner de faux résultats.
- **Pourquoi l'heure :** le résultat du test est en kWh, et les instants du scénario sont en heures (1 h, 2 h…).
- **Exemple suivi :** `HairDryerSimulationConfigurationI`.

### HotteElectricityModel — fait

- **Rôle :** le cœur de la simulation. Il reçoit les événements, garde l'état (allumée ou éteinte) et la vitesse, exporte le courant `currentIntensity` vers le compteur et additionne l'énergie consommée en kWh.
- **Classe mère `AtomicHIOA` :** un modèle atomique qui peut **exporter une variable** (`@ExportedVariable`). C'est par cette variable que le compteur lira le courant.
- **Les 4 puissances :** un champ par vitesse (60, 120, 200, 300 W), lu dans `Hotte`. Chacune peut être changée au lancement par un paramètre (`VITESSE1_CONSUMPTION_RPNAME`, etc.), sans toucher au code.
- **`setNewIntensity` :** calcule I = P / U selon la vitesse ; 0 A si la hotte est éteinte.
- **`setMode` :** vérifie que la hotte est allumée. Si la vitesse demandée est déjà en cours, il ne fait rien ; sinon, il change la vitesse et le courant.
- **Piège évité dans le `switch` :** chaque cas finit par `break`. Sans lui, Java continue dans le cas suivant, et VITESSE2 donnerait le courant du BOOST.
- **`userDefinedExternalTransition` :** à chaque événement, on ajoute d'abord l'énergie de l'intervalle écoulé (avec l'ancien courant), puis on exécute l'événement.
- **`endSimulation` :** ajoute l'énergie du dernier intervalle, entre le dernier événement et la fin de la simulation.
- **Notre ajout dans les invariants :** les puissances doivent être croissantes (vitesse 1 < 2 < 3 < boost).
- **Exemple suivi :** `HairDryerElectricityModel`.

### HotteCoupledModel — fait

- **Rôle :** la boîte (`CoupledModel`) qui contient le testeur et le modèle de puissance. Elle ne contient aucun calcul.
- **Le constructeur** reçoit tout du lanceur : les sous-modèles, les événements importés et réexportés, et les connexions entre les modèles. Il les passe à `super(...)`.
- **Pourquoi une classe à part :** le moteur de simulation a besoin d'un modèle racine qui regroupe les modèles atomiques. Plus tard, dans la simulation globale, la hotte ne sera qu'une partie d'un modèle couplé plus grand.
- **Exemple suivi :** `HairDryerCoupledModel`.

### HotteUnitTesterModel — fait

- **Rôle :** le testeur. Il joue un **scénario fixe** : il envoie les événements aux heures prévues.
- **Classe mère `AbstractScenarioBasedAtomicModel` :** un modèle fourni qui sait jouer un `SimulationScenario`. Notre classe ne fait que le configurer.
- **`@ModelExternalEvents(exported = ...)` :** le testeur **émet** (exporte) `SwitchOnHotte`, `SwitchOffHotte` et `SetModeHotte`. Le modèle de puissance, lui, les **importe**.
- **`setSimulationRunParameters` :** récupère le scénario donné par le lanceur, sous le nom `SIMULATION_SCENARIO`.
- **Exemple suivi :** `HairDryerUnitTesterModel`.

### RunHotteUnitaryMILSimulation — fait, test réussi (0,56 kWh)

- **Rôle :** construire la simulation, lui donner le scénario, la lancer et afficher le rapport.
- **Les étapes du `main` :**
  1. **Décrire les modèles atomiques** : le modèle de puissance (`AtomicHIOA_Descriptor`, parce qu'il exporte une variable) et le testeur (`AtomicModelDescriptor`).
  2. **Décrire la boîte** (`CoupledModelDescriptor`) : ses deux sous-modèles et ses 3 connexions. Une connexion relie un `EventSource` (qui envoie, quel événement) à un ou plusieurs `EventSink` (qui reçoit).
  3. **Créer l'architecture** avec la boîte comme racine, puis le simulateur (`constructSimulator()`).
  4. **Donner le scénario au testeur**, comme paramètre de simulation (`SIMULATION_SCENARIO`), puis lancer de 0 h à 6 h.
- **Le scénario (`classical()`)** : le texte Gherkin, l'heure de début et de fin, et 4 `SimulationStep`. Chaque étape dit à quelle heure le testeur envoie quel événement.
- **Piège rencontré :** sans le descripteur du modèle couplé, le simulateur ne trouve pas la racine et s'arrête au démarrage (`coupledModelDescriptors.containsKey(rootModelURI)`).
- **Exemple suivi :** `RunHairDryerUnitaryMILSimulation`.

### À faire (seulement s'il reste du temps)

| Classe | Rôle | Exemple suivi |
|---|---|---|
| `HotteSimpleUserModel` | utilisateur au hasard (à la fin, pas noté) | `HairDryerSimpleUserModel` |
| `RunHotteSimpleUserMILSimulation` | lance la simulation sur 24 h (à la fin, pas noté) | `RunHairDryerSimpleUserMILSimulation` |

## 3 bis. Le réfrigérateur, classe par classe

Le réfrigérateur suit le radiateur fourni (`heater.mil`), « à l'envers » : il refroidit au lieu de chauffer. Il a deux modèles qui reçoivent des événements : le modèle de puissance et le modèle de température.

### RefrigerateurOperationI — fait

- **Rôle :** les opérations communes aux **deux modèles** (puissance et température) : `getState()`, `setState(RefrigerateurState)` avec les états OFF, ON et COOLING, et `setMode(RefrigerateurMode, Time)`.
- **Pourquoi `getState` / `setState` et pas `turnOn`, `turnOff` comme la hotte :** allumer, éteindre, refroidir et arrêter de refroidir vont vers les deux modèles. Avec `getState` et `setState`, c'est **l'événement** qui vérifie l'état de départ et met le nouvel état : la logique est écrite une seule fois, dans l'événement, et les deux modèles n'ont qu'à garder l'état.
- **Notre choix pour `setMode` :** le radiateur, lui, fait viser le modèle de puissance directement par `SetPowerHeater`. Nous avons mis `setMode` dans l'interface, comme pour la hotte : l'événement ne dépend que de l'interface, jamais de la classe concrète du modèle. Conséquence : le modèle de température doit aussi avoir un `setMode`, qui ne fait rien (le mode ne change que la puissance), et l'événement `SetModeRefrigerateur` n'est relié qu'au modèle de puissance.
- **Exemple suivi :** `HeaterOperationI`.

### Les événements du frigo — faits

| Événement | Ce qu'il fait | Priorité au même instant |
|---|---|---|
| `SwitchOnRefrigerateur` | vérifie OFF, puis passe à ON | avant tout |
| `SwitchOffRefrigerateur` | vérifie « pas OFF », puis passe à OFF | après tout |
| `Cool` | vérifie ON, puis passe à COOLING | après SwitchOn et DoNotCool |
| `DoNotCool` | vérifie COOLING, puis passe à ON | après SwitchOn seulement |
| `SetModeRefrigerateur` | transporte le mode (`ModeValue`), appelle `setMode` | seulement avant SwitchOff |

- **Pourquoi `DoNotCool` passe avant `Cool` :** si les deux arrivent au même instant, on arrête d'abord de refroidir puis on recommence : l'état final est COOLING, sans passer par un état interdit.
- **`RefrigerateurEventI` :** interface vide qui donne un type commun aux événements du frigo, comme `HeaterEventI`.
- **Les `assert` sur l'état :** un événement arrivé dans un mauvais état (refroidir un frigo éteint) arrête tout de suite la simulation au lieu de donner un faux résultat.
- **Exemples suivis :** `SwitchOnHeater`, `SwitchOffHeater`, `Heat`, `DoNotHeat`, `SetPowerHeater`.
- **Tous héritent de `ES_Event` :** comme pour la hotte, `ES_Event` marche partout (testeur à scénario ou utilisateur au hasard).

### RefrigerateurSimulationConfigurationI — fait

- **Rôle :** même rôle que pour la hotte : l'unité de temps (l'heure) et la vérification des unités au démarrage.
- **En plus de la hotte :** on vérifie que la température du frigo est en degrés Celsius, parce que le modèle de température calcule en °C. Une température en Fahrenheit donnerait des résultats faux sans erreur.
- **Différence avec la hotte :** le frigo n'a pas de `RefrigerateurImplementationI` ; on appelle `RefrigerateurConfigurationI.staticInvariants()` à la place.
- **Exemples suivis :** ta `HotteSimulationConfigurationI` et `HeaterSimulationConfigurationI`.

### RefrigerateurElectricityModel — fait (corrigé le 11/12)

- **Rôle :** calculer le courant du frigo et l'exporter vers le compteur. Il exporte aussi `currentCoolingPower`, la puissance du mode en cours, que le modèle de température lira.
- **3 états, 3 courants :** OFF donne 0 A. ON (allumé, ne refroidit pas) donne 5 W / 220 V. COOLING donne la puissance du mode / 220 V : ECO 50 W, NORMAL 100 W, RAPIDE 150 W.
- **Différence clé avec la hotte : la transition interne immédiate.** `setState(s)` ne reçoit pas l'heure, donc il ne peut pas changer le courant lui-même. Il met `consumptionHasChanged = true` ; `timeAdvance()` renvoie alors 0 ; le simulateur fait tout de suite une transition interne, et c'est elle qui met le nouveau courant selon l'état.
- **`setMode` :** change le mode et `currentCoolingPower`, sans toucher au courant directement. Le courant ne change vraiment que si le frigo est en COOLING ; en ON, il reste à 5 W. On peut changer de mode en ON ou en COOLING, pas en OFF.
- **Au départ :** courant 0, puissance de refroidissement = celle du mode NORMAL (100 W), initialisés dans `fixpointInitialiseVariables`.
- **Erreurs corrigées :** il manquait `userDefinedExternalTransition` (les événements n'étaient jamais exécutés) ; `Cool` et `DoNotCool` manquaient dans `imported` ; `setMode` reprenait la logique de la hotte ; la puissance de départ était 150 W au lieu de 100 W.
- **Exemples suivis :** `HeaterElectricityModel` (la structure) et ta `HotteElectricityModel` (le mode).

### RefrigerateurInternalTemperatureModel — fait (15/12)

- **Rôle :** calculer la température à l'intérieur du frigo et l'exporter (`currentTemperature`).
- **Ce qu'il reçoit :** la température de la cuisine (`externalTemperature`) et la puissance de refroidissement du mode (`currentCoolingPower`), venant du modèle électrique. Événements : `SwitchOffRefrigerateur`, `Cool`, `DoNotCool`.
- **Comment il calcule :** toutes les 60 s (`timeAdvance`), méthode d'Euler : `nouvelle = ancienne + dérivée × durée`.
- **La dérivée = deux effets qui s'additionnent :**
  - la chaleur qui entre toujours : `(cuisine − intérieur) / 50` ; le frigo est bien isolé, donc ça monte lentement ;
  - le froid, seulement en COOLING : `(−20 − intérieur) / constante`, et la constante est plus petite quand la puissance est grande. Donc RAPIDE refroidit plus vite qu'ECO.
- **Ordres de grandeur, à 4 °C avec une cuisine à 20 °C :** sans refroidir, +0,3 °C/h ; en ECO −1,7 °C/h ; NORMAL −3,7 °C/h ; RAPIDE −5,7 °C/h.
- **Pourquoi la constante de refroidissement vaut 4 et non 40 comme le radiateur :** avec 40, en ECO le froid produit était plus faible que la chaleur qui entre ; le frigo se réchauffait même en COOLING.
- **`setMode` est vide :** il est dans l'interface, mais le mode arrive par la variable `currentCoolingPower`, pas par un événement.
- **Initialisation :** la température de départ (4 °C) n'est posée qu'une fois la température extérieure connue, car la dérivée en dépend (`fixpointInitialiseVariables`).
- **Rapport :** la température moyenne sur la simulation.
- **Exemple suivi :** `HeaterInternalTemperatureModel`.

### UnitTestExternalTemperatureModel (frigo) — fait (15/12)

- **Rôle :** fournir la température de la cuisine (`externalTemperature`) au modèle de température du frigo, pour le test unitaire.
- **Constante à 20 °C :** `timeAdvance` renvoie l'infini, donc elle ne change jamais. On veut voir seulement l'effet du frigo.
- **Différence avec le radiateur :** 20 °C (une cuisine) au lieu de 5 °C (dehors).
- **Pour le modèle global plus tard :** on pourra la remplacer par une température qui varie dans la journée.

### RefrigerateurCoupledModel — fait (15/12)

- **Rôle :** regrouper les modèles du test du frigo en un seul modèle, comme `HotteCoupledModel`.
- **Différence avec la hotte :** un 2e constructeur, avec 3 paramètres en plus pour les **variables partagées** (`importedVars`, `reexportedVars`, `bindings`).
- **Pourquoi :** la hotte n'échangeait que des événements. Les modèles du frigo échangent aussi des variables : la température de la cuisine et la puissance de refroidissement vont vers le modèle de température. `bindings` dit quelle variable exportée est reliée à quelle variable importée.
- **Exemple suivi :** `HeaterCoupledModel`.

### RefrigerateurUnitTesterModel — fait (15/12)

- **Rôle :** envoyer les événements du frigo aux instants écrits dans le scénario du lanceur, comme `HotteUnitTesterModel`.
- **Différence avec la hotte :** il exporte 5 événements au lieu de 3 : `Cool` et `DoNotCool` en plus.
- **Le scénario n'est pas dans cette classe :** le lanceur le passe dans les paramètres de simulation ; `setSimulationRunParameters` le récupère.

### Suspendre et reprendre le frigo — fait, test réussi (0,2625 kWh) le 15/12

- **Comme l'étape 1 (`Refrigerateur.suspend()` / `resume()`)** : suspendre met l'état à ON (arrête de refroidir) et note `suspended = true` ; reprendre remet `suspended = false`, l'état reste ON. Un frigo suspendu ne peut pas refroidir.
- **Interface :** `isSuspended()` et `setSuspended(boolean)` ajoutées à `RefrigerateurOperationI`, et implémentées dans les deux modèles (chacun reçoit les événements séparément).
- **2 événements :** `SuspendRefrigerateur` (vérifie : pas OFF, pas déjà suspendu) et `ResumeRefrigerateur` (vérifie : ON et suspendu). Ils vont aux **deux** modèles.
- **`Cool` vérifie maintenant que le frigo n'est pas suspendu.**
- **Priorités au même instant :** SwitchOn, puis Resume, puis DoNotCool, puis Cool, puis Suspend, puis SetMode, puis SwitchOff. Resume passe avant Cool pour qu'on puisse reprendre puis refroidir au même instant. `Cool` et `DoNotCool` ont été mis à jour pour rester cohérents.
- **Le courant :** `setSuspended` ne le change pas ; c'est le passage à l'état ON qui déclenche la transition interne (5 W).

### RunRefrigerateurUnitaryMILSimulation — fait, test réussi (0,26 kWh, puis 0,2625 kWh avec la suspension) le 15/12

- **4 modèles :** électricité, température, température extérieure (avec variables : `AtomicHIOA_Descriptor`) et le testeur (`AtomicModelDescriptor`).
- **Événements :** SwitchOn, SwitchOff, Cool et DoNotCool vont aux **deux** modèles (électricité et température), car les deux doivent connaître l'état. SetMode ne va qu'au modèle électrique.
- **Variables (`bindings`), nouveau par rapport à la hotte :** `externalTemperature` (extérieur → température) et `currentCoolingPower` (électricité → température).
- **Modèle couplé :** `CoupledHIOA_Descriptor`, parce qu'il relie aussi des variables.
- **Correction faite en écrivant le lanceur :** le modèle de température importe aussi `SwitchOnRefrigerateur`. Il démarre OFF et `Cool` vérifie l'état ON ; sans SwitchOn, il serait resté OFF et `Cool` aurait échoué. (Le radiateur du prof contourne ça en démarrant ON.)
- **Correction d'affichage :** ajout de `toString()` dans les deux rapports, comme pour la hotte ; sinon le lanceur affichait l'adresse de l'objet.

## 3 ter. Le modèle global (hotte + frigo + compteur) — fait, test réussi le 15/12

Fichiers : `equipements/meter/mil/ElectricMeterElectricityModel.java`, `global/GlobalSimulationConfigurationI.java`, `global/GlobalCoupledModel.java`, `global/RunGlobalMILSimulation.java`.

### Le compteur (`ElectricMeterElectricityModel`)

- **Rôle :** additionner le courant de chaque appareil et cumuler l'énergie de la maison.
- **Version simplifiée de celui du prof :** seulement la consommation ; pas de panneaux solaires, batteries ni générateur.
- **Il importe** `currentHotteIntensity` et `currentRefrigerateurIntensity`. Les appareils exportent tous `currentIntensity` ; le lanceur les **renomme** en les reliant au compteur.
- **Toutes les 60 s :** il ajoute l'énergie de la minute écoulée (courant total × 220 V × durée), puis relit les courants.
- **Pour ajouter le café (binôme) :** une variable importée de plus, ajoutée dans `computeTotalIntensity` et `fixpointInitialiseVariables`, et une liaison de plus dans le lanceur.

### Le modèle global et le lanceur

- **`GlobalCoupledModel` :** la maison entière dans une seule boîte ; son rapport regroupe les rapports des appareils et du compteur.
- **Le lanceur** reprend les modèles et les connexions des deux tests unitaires, plus deux liaisons vers le compteur.
- **Un seul scénario pour les deux testeurs :** chacun n'exécute que les étapes qui portent son URI. Les étapes doivent être **dans l'ordre du temps** (hotte et frigo mélangés), sinon la bibliothèque refuse le scénario.
- **`select` : le compteur passe en dernier.** Quand plusieurs modèles agissent au même instant, la bibliothèque en choisit un **au hasard**. Le compteur lisait parfois l'ancien courant et le gardait 1 minute de trop : 0,81275 kWh au lieu de 0,8225. En le faisant passer en dernier, il lit toujours les nouveaux courants. Le prof fait la même chose pour le soleil et les panneaux solaires.

### Résultat

- Hotte : **0,56 kWh** ; frigo : **0,2625 kWh** ; compteur : **0,8225 kWh** = 0,56 + 0,2625. Identique sur 3 lancements.
- Le compteur voit chaque changement à l'heure exacte (1 h, 2 h, 3 h, 3 h 30, 4 h, 4 h 30, 5 h, 5 h 30).

## 4. Questions possibles à l'oral

**Que montre la simulation globale ?**
Que les appareils marchent ensemble et que le compteur additionne bien leurs consommations : 0,56 (hotte) + 0,2625 (frigo) = 0,8225 kWh, trouvé exactement par le compteur. C'est la base du scénario final, où le HEM lira le compteur pour décider de suspendre le frigo.

**Pourquoi avez-vous redéfini `select` dans les modèles couplés ?**
Quand plusieurs modèles agissent au même instant, la bibliothèque choisit l'ordre **au hasard**. Avant la correction, la température moyenne du frigo valait 1,179 ou 1,191 °C selon le lancement, et le compteur trouvait parfois 0,81275 au lieu de 0,8225 kWh. Maintenant l'ordre est fixé : d'abord les testeurs et les modèles de puissance, puis le modèle de température (il voit le nouvel état et la nouvelle puissance), puis le compteur (il lit les nouveaux courants). Résultats identiques à chaque lancement : 0,2625 kWh et 1,179 °C pour le frigo, 0,8225 kWh pour le compteur. Le prof fait la même chose pour le soleil et les panneaux solaires.

**Pourquoi le modèle exporte un courant (en ampères) et pas une puissance ?**
Le compteur fourni additionne des ampères (`ElectricMeterConfigurationI.POWER_UNIT = AMPERES`). On divise donc la puissance par la tension : I = P / U, avec U = 220 V.

**Quel résultat doit donner le test unitaire de la hotte ?**
Scénario : allumer à 1 h (VITESSE1, 60 W), VITESSE3 à 2 h (200 W), BOOST à 3 h (300 W), éteindre à 4 h.
Courants : 0,27 A, puis 0,91 A, puis 1,36 A, puis 0 A.
Énergie : 0,06 + 0,20 + 0,30 = **0,56 kWh**.
Résultat obtenu le 10/12 : `total consumption in kwh = 0.56`, avec les courants 0,2727 A, 0,9091 A, 1,3636 A, puis 0 A. Le calcul à la main et la simulation sont d'accord.

**Quel résultat doit donner le test unitaire du frigo ?** (version finale, avec suspendre / reprendre)
Scénario : allumer à 1 h (5 W), refroidir à 2 h (NORMAL, 100 W), RAPIDE à 3 h (150 W), **suspendre à 3 h 30 (5 W)**, **reprendre à 4 h (5 W)**, refroidir à 4 h 30 (RAPIDE, 150 W), arrêter de refroidir à 5 h (5 W), éteindre à 5 h 30.
Énergie : 0,005 + 0,100 + 0,075 + 0,005 + 0,075 + 0,0025 = **0,2625 kWh**. Obtenu le 15/12 : `0.2624999999999991` (arrondi des nombres à virgule).
Température (cuisine à 20 °C, départ à 4 °C) : 4,6 °C à 2 h ; elle baisse en refroidissant jusqu'à −1,1 °C à 3 h 30 ; **pendant la suspension elle remonte** (−0,9 °C à 4 h, −0,7 °C à 4 h 30) ; elle redescend à −2,8 °C à 5 h, puis remonte lentement. Moyenne calculée à la main 1,179 °C ; simulation **1,179 °C**.
(Première version, sans suspension : 0,26 kWh et 0,84 °C, aussi vérifiés.)

**Pourquoi suspendre et reprendre ?**
C'est le levier du HEM sur le frigo : quand la maison consomme trop, il le suspend (100–150 W → 5 W), puis le reprend. Le prix à payer se voit dans le modèle de température : pendant la suspension, la température remonte. Le HEM doit reprendre le frigo avant qu'il dépasse 8 °C.

**Pourquoi le frigo descend sous 0 °C dans le test ?**
Parce que le testeur le fait refroidir 2 heures sans s'arrêter, pour bien voir l'effet. Dans le vrai système, c'est le thermostat ou le HEM qui envoie `Cool` / `DoNotCool` pour rester entre 2 et 8 °C.

**Pourquoi `timeAdvance()` renvoie l'infini dans le modèle de puissance ?**
La hotte ne change pas d'état toute seule : elle attend un événement. Le temps avant la prochaine transition interne est donc infini.

**Pourquoi compte-t-on l'énergie avant d'appliquer l'événement ?**
Pendant le temps écoulé depuis le dernier événement, c'est l'ancienne vitesse qui consommait. Il faut donc ajouter l'énergie de cet intervalle avec l'ancien courant, puis changer de vitesse.

**Pourquoi `timeAdvance()` renvoie parfois 0 dans le modèle du frigo ?**
Parce que `setState` ne connaît pas l'heure : il signale seulement que la consommation a changé. `timeAdvance()` renvoie 0 pour déclencher tout de suite une transition interne, qui met le nouveau courant. Ensuite il renvoie de nouveau l'infini.

**Qui appelle le modèle de puissance ?**
Personne directement. Le testeur crée des événements ; le moteur de simulation les envoie au modèle grâce aux connexions déclarées dans le lanceur ; l'événement appelle lui-même la bonne méthode (`executeOn`).

**Pourquoi l'aspirateur n'a pas de simulateur ?**
L'aspirateur est l'appareil incontrôlable (I), le moins complexe. La fiche du socle dit qu'il vaut mieux moins d'appareils qui marchent jusqu'au scénario final que plus d'appareils qui ne marchent pas, et elle classe les appareils A > V > S > I. On a donc gardé la machine à café (A), le réfrigérateur (V) et la hotte (S). L'aspirateur sera ajouté à la fin s'il reste du temps.

## 5. Phrases prêtes pour l'oral

- « Pour l'étape 2, chaque appareil a un modèle de puissance qui réagit à des événements et exporte son courant vers le compteur. »
- « Nous avons suivi le schéma du sèche-cheveux fourni, et adapté ce qui change : la hotte a quatre vitesses, donc un seul événement `SetModeHotte` qui transporte la vitesse choisie. »
- « Nos événements héritent de `ES_Event`, parce que le modèle d'utilisateur au hasard planifie des événements de ce type. »
- « Chaque test unitaire a un résultat calculé à la main avant de lancer la simulation : 0,56 kWh pour la hotte. »

## 6. Journal des décisions

| Date | Décision | Pourquoi |
|---|---|---|
| 10/12 | Trois appareils à l'étape 2 : hotte, réfrigérateur, machine à café | Finir complètement peu d'appareils plutôt que beaucoup à moitié |
| 10/12 | `setMode(HotteMode, Time)` au lieu de `setHigh` / `setLow` | La hotte a 4 vitesses |
| 10/12 | Un seul événement `SetModeHotte` qui transporte la vitesse | Éviter 4 classes presque identiques ; même idée que `SetPowerHeater` |
| 10/12 | Événements de la hotte dérivés de `ES_Event` | Nécessaire pour l'utilisateur au hasard (`AtomicES_Model`) |
| 10/12 | `executeOn` passe par `HotteOperationI`, pas par la classe du modèle | L'événement ne dépend pas de la classe concrète ; même choix que le sèche-cheveux |
| 10/12 | Priorités au même instant : allumer, puis vitesse, puis éteindre | Ne jamais changer la vitesse d'une hotte éteinte |
| 10/12 | Vérification des unités au démarrage (`staticInvariants`) | Une unité fausse donnerait un courant faux sans erreur |
| 10/12 | Test unitaire de la hotte réussi : 0,56 kWh | Le modèle de puissance est validé avant l'étape 3 |
| 10/12 | L'utilisateur au hasard de la hotte est remis à la fin | Pas noté d'après la fiche du socle ; le frigo (V) passe avant |
| 11/12 | Frigo : `getState` / `setState` dans l'interface, comme le radiateur | Les événements vont vers deux modèles ; la logique reste dans l'événement |
| 11/12 | Frigo : `setMode` aussi dans l'interface | L'événement ne dépend que de l'interface, comme pour la hotte ; le modèle de température l'ignore |
| 11/12 | Frigo : `setMode` change `currentCoolingPower`, pas le courant | C'est l'état (ON ou COOLING) qui décide du courant ; la transition interne le calcule |
| 11/12 | Frigo : courant mis à jour par une transition interne immédiate | `setState` n'a pas l'heure ; même solution que le radiateur fourni |
| 15/12 | Frigo : le mode arrive au modèle de température par une variable, pas par un événement | Le modèle électrique calcule déjà la puissance du mode ; pas de double logique |
| 15/12 | Frigo : constantes 4 °C au départ, −20 °C pour le froid, isolation 50, transfert 4 | Le frigo doit refroidir dans les 3 modes et se réchauffer lentement quand il ne refroidit pas |
| 15/12 | Frigo : SwitchOn envoyé aussi au modèle de température | Il démarre OFF comme le vrai frigo ; sinon `Cool` échoue |
| 15/12 | Test unitaire du frigo réussi : 0,26 kWh, température moyenne 0,84 °C | Les deux résultats correspondent au calcul à la main |
| 15/12 | Suspendre / reprendre ajoutés au frigo en simulation, même logique qu'à l'étape 1 | C'est le levier du HEM pour le scénario final ; test réussi : 0,2625 kWh, 1,179 °C |
| 15/12 | Premier modèle global : hotte + frigo + compteur simplifié (sans café ni production) | Avancer vers le scénario final ; le café du binôme se branche ensuite en 3 lignes |
| 15/12 | Dans le modèle global, le compteur passe en dernier au même instant (`select`) | Sinon il lit parfois l'ancien courant : 0,81275 au lieu de 0,8225 kWh |
| 15/12 | Dans le couplé du frigo (et le global), le modèle de température passe après les autres (`select`) | Résultat stable : toujours 1,179 °C, au lieu de 1,179 ou 1,191 selon le hasard |
| 10/12 | Dans le modèle, `setMode` ignore la vitesse déjà en cours | L'utilisateur au hasard peut tirer deux fois la même vitesse ; le composant de l'étape 1, lui, la refuse |
