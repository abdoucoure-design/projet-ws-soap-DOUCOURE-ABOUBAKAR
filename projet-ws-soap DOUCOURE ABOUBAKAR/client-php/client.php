<?php
/**
 * Client SOAP PHP : demontre l'interoperabilite entre un serveur Java
 * et un client PHP via le protocole SOAP standard (HTTP + XML).
 */

$url = "http://localhost:9191/BanqueWS?wsdl";

try {
    $client = new SoapClient($url, [
        "cache_wsdl" => WSDL_CACHE_NONE,
        "trace"      => true,
        "exceptions" => true,
    ]);

    echo "=== Test conversionEuroToDH(100) ===\n";
    $p1 = new stdClass();
    $p1->montant = 100;
    $r1 = $client->__soapCall("conversionEuroToDH", [$p1]);
    echo "100 EUR = " . $r1->montantDH . " DH\n\n";

    echo "=== Test getCompte(1) ===\n";
    $p2 = new stdClass();
    $p2->code = 1;
    $r2 = $client->__soapCall("getCompte", [$p2]);
    echo "Code : " . $r2->compte->code . " | Solde : " . $r2->compte->solde
        . " | Date : " . $r2->compte->dateCreation . "\n\n";

    echo "=== Test listComptes() ===\n";
    $r3 = $client->__soapCall("listComptes", []);
    $comptes = is_array($r3->comptes) ? $r3->comptes : [$r3->comptes];
    foreach ($comptes as $c) {
        echo "  -> Code : " . $c->code . " | Solde : " . $c->solde . "\n";
    }

    echo "\n=== Requete SOAP brute (dernier appel) ===\n";
    echo $client->__getLastRequest() . "\n";

    echo "\n=== Reponse SOAP brute (dernier appel) ===\n";
    echo $client->__getLastResponse() . "\n";

} catch (Exception $e) {
    echo "Erreur : " . $e->getMessage() . "\n";
}
