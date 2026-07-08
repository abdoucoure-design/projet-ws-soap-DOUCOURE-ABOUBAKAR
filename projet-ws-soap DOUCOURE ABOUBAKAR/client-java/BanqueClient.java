import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Client SOAP Java minimaliste : envoie directement des enveloppes SOAP
 * (XML) au web service via java.net.http.HttpClient (inclus dans le JDK
 * depuis Java 11, aucune dependance externe necessaire).
 *
 * Plus simple qu'un Stub genere par wsimport de l'interface WSDL, tout en restant
 * un vrai client SOAP (memes echanges HTTP+XML qu'un client "officiel").
 */
public class BanqueClient {

    static final String URL = "http://localhost:9191/BanqueWS";

    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        System.out.println(">>> 1) Test conversionEuroToDH(100)");
        String reqConversion = enveloppe("<conversionEuroToDH xmlns=\"http://ws.projet.ma/\">"
                + "<montant>100</montant></conversionEuroToDH>");
        System.out.println(envoyer(client, reqConversion));

        System.out.println("\n>>> 2) Test getCompte(1)");
        String reqCompte = enveloppe("<getCompte xmlns=\"http://ws.projet.ma/\">"
                + "<code>1</code></getCompte>");
        System.out.println(envoyer(client, reqCompte));

        System.out.println("\n>>> 3) Test listComptes()");
        String reqListe = enveloppe("<listComptes xmlns=\"http://ws.projet.ma/\"/>");
        System.out.println(envoyer(client, reqListe));
    }

    static String enveloppe(String corps) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body>" + corps + "</soap:Body>"
                + "</soap:Envelope>";
    }

    static String envoyer(HttpClient client, String enveloppeXml) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(URL))
                .header("Content-Type", "text/xml; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(enveloppeXml))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return "Reponse SOAP recue :\n" + response.body();
    }
}
