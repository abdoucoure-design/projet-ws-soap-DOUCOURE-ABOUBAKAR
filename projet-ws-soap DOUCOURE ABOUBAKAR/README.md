# Web Service SOAP « BanqueWS » 

Juste le JDK (et PHP pour tester le client PHP).

```
projet-ws-soap-minimal/
├── server/BanqueServer.java      -> le Web Service + le serveur (point 1, 2, 3)
├── client-java/BanqueClient.java -> client SOAP Java (point 5)
├── client-php/client.php         -> client SOAP PHP (point 7)
└── README.md
```

## 1. Lancer le serveur

```bash
cd server
javac BanqueServer.java
java BanqueServer
```

Vous devez voir :
```
Web Service BanqueWS demarre !
Endpoint : http://localhost:9191/BanqueWS
WSDL     : http://localhost:9191/BanqueWS?wsdl
```

Laissez ce terminal ouvert.

## 2. Consulter le WSDL dans un navigateur (point 3)

Ouvrez : http://localhost:9191/BanqueWS?wsdl

## 3. Tester avec SoapUI (point 4)

New SOAP Project → collez l'URL du WSDL ci-dessus → SoapUI génère les requêtes
pour les 3 opérations (conversionEuroToDH, getCompte, listComptes).

## 4. Lancer le client Java (point 5)

Dans un **nouveau** terminal (le serveur doit rester lancé) :
```bash
cd client-java
javac BanqueClient.java
java BanqueClient
```

## 5. Lancer le client PHP (point 7)

```bash
cd client-php
php client.php
```
(nécessite l'extension PHP `soap` : `sudo apt install php-cli php-soap`)

## Ce que fait chaque opération

| Opération              | Description                              |
|-------------------------|-------------------------------------------|
| conversionEuroToDH(montant) | Convertit un montant EUR en DH (taux 11.3) |
| getCompte(code)         | Retourne un compte (code, solde, date)    |
| listComptes()           | Retourne une liste de 3 comptes           |

