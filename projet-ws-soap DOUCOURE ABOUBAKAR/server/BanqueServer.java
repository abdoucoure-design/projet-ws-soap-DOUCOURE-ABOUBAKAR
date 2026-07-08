import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * ============================================================================
 *  Web Service SOAP "BanqueWS" - version minimaliste (100% Java standard)
 * ============================================================================
 *  Aucune librairie externe requise (pas de Maven, pas de jar a telecharger) :
 *  seulement le JDK. Ideal pour un TP simple et rapide a lancer.
 *
 *  Le serveur expose 2 choses sur http://localhost:9191/BanqueWS :
 *    - GET  ...?wsdl   -> le contrat WSDL (consultable dans un navigateur)
 *    - POST ...        -> les appels SOAP (XML) des 3 operations demandees
 *
 *  Operations :
 *    1) conversionEuroToDH(montant)
 *    2) getCompte(code)
 *    3) listComptes()
 * ============================================================================
 */
public class BanqueServer {

    static final String NS = "http://ws.projet.ma/";
    static final double TAUX_EUR_DH = 11.3;
    static final Random RANDOM = new Random();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", 9191), 0);
        server.createContext("/BanqueWS", new BanqueHandler());
        server.setExecutor(null);
        server.start();

        System.out.println("=========================================================");
        System.out.println(" Web Service BanqueWS demarre !");
        System.out.println(" Endpoint : http://localhost:9191/BanqueWS");
        System.out.println(" WSDL     : http://localhost:9191/BanqueWS?wsdl");
        System.out.println("=========================================================");
    }

    static class BanqueHandler implements HttpHandler {

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String query = exchange.getRequestURI().getQuery();

            if ("GET".equalsIgnoreCase(method) && query != null && query.contains("wsdl")) {
                repondre(exchange, 200, "text/xml", WSDL);
                return;
            }

            if ("POST".equalsIgnoreCase(method)) {
                try {
                    String corpsRequete = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    String reponse = traiterRequeteSoap(corpsRequete);
                    repondre(exchange, 200, "text/xml", reponse);
                } catch (Exception e) {
                    String fault = enveloppeFault(e.getMessage());
                    repondre(exchange, 500, "text/xml", fault);
                }
                return;
            }

            repondre(exchange, 404, "text/plain", "Ressource non trouvee");
        }
    }

    /** Analyse le XML SOAP recu, determine l'operation appelee et construit la reponse. */
    static String traiterRequeteSoap(String corpsRequete) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder builder = dbf.newDocumentBuilder();
        Document doc = builder.parse(new ByteArrayInputStream(corpsRequete.getBytes(StandardCharsets.UTF_8)));

        NodeList bodyList = doc.getElementsByTagNameNS("http://schemas.xmlsoap.org/soap/envelope/", "Body");
        Element body = (Element) bodyList.item(0);

        Element operationElement = premierElementEnfant(body);
        String operation = operationElement.getLocalName();

        switch (operation) {
            case "conversionEuroToDH": {
                double montant = Double.parseDouble(texteEnfant(operationElement, "montant"));
                double resultat = montant * TAUX_EUR_DH;
                return enveloppeReponse("conversionEuroToDHResponse",
                        "<montantDH>" + resultat + "</montantDH>");
            }
            case "getCompte": {
                int code = Integer.parseInt(texteEnfant(operationElement, "code"));
                String xmlCompte = xmlCompte(code, soldeAleatoire());
                return enveloppeReponse("getCompteResponse", "<compte>" + xmlCompte + "</compte>");
            }
            case "listComptes": {
                StringBuilder sb = new StringBuilder();
                for (int code = 1; code <= 3; code++) {
                    sb.append("<comptes>").append(xmlCompte(code, soldeAleatoire())).append("</comptes>");
                }
                return enveloppeReponse("listComptesResponse", sb.toString());
            }
            default:
                throw new IllegalArgumentException("Operation inconnue : " + operation);
        }
    }

    static double soldeAleatoire() {
        return Math.round(RANDOM.nextDouble() * 9000 * 100.0) / 100.0;
    }

    static String xmlCompte(int code, double solde) {
        return "<code>" + code + "</code>"
                + "<solde>" + solde + "</solde>"
                + "<dateCreation>" + LocalDateTime.now() + "</dateCreation>";
    }

    static Element premierElementEnfant(Element parent) {
        NodeList enfants = parent.getChildNodes();
        for (int i = 0; i < enfants.getLength(); i++) {
            if (enfants.item(i) instanceof Element) {
                return (Element) enfants.item(i);
            }
        }
        throw new IllegalStateException("Aucun element trouve dans le Body SOAP");
    }

    static String texteEnfant(Element parent, String nomBalise) {
        NodeList liste = parent.getElementsByTagName(nomBalise);
        if (liste.getLength() == 0) {
            // essai sans prefixe de namespace au cas ou
            liste = parent.getElementsByTagNameNS("*", nomBalise);
        }
        return liste.item(0).getTextContent().trim();
    }

    static String enveloppeReponse(String nomBalise, String contenuXml) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body>"
                + "<" + nomBalise + " xmlns=\"" + NS + "\">" + contenuXml + "</" + nomBalise + ">"
                + "</soap:Body>"
                + "</soap:Envelope>";
    }

    static String enveloppeFault(String message) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body><soap:Fault>"
                + "<faultcode>soap:Server</faultcode>"
                + "<faultstring>" + message + "</faultstring>"
                + "</soap:Fault></soap:Body></soap:Envelope>";
    }

    static void repondre(HttpExchange exchange, int code, String contentType, String contenu) throws IOException {
        byte[] octets = contenu.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        exchange.sendResponseHeaders(code, octets.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(octets);
        }
    }

    /** WSDL ecrit a la main : simple, lisible, et conforme au style document/literal. */
    static final String WSDL = """
            <?xml version="1.0" encoding="UTF-8"?>
            <wsdl:definitions name="BanqueWS"
                targetNamespace="http://ws.projet.ma/"
                xmlns:tns="http://ws.projet.ma/"
                xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/"
                xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/">

                <wsdl:types>
                    <xsd:schema targetNamespace="http://ws.projet.ma/">

                        <xsd:complexType name="compteType">
                            <xsd:sequence>
                                <xsd:element name="code" type="xsd:int"/>
                                <xsd:element name="solde" type="xsd:double"/>
                                <xsd:element name="dateCreation" type="xsd:string"/>
                            </xsd:sequence>
                        </xsd:complexType>

                        <xsd:element name="conversionEuroToDH">
                            <xsd:complexType><xsd:sequence>
                                <xsd:element name="montant" type="xsd:double"/>
                            </xsd:sequence></xsd:complexType>
                        </xsd:element>
                        <xsd:element name="conversionEuroToDHResponse">
                            <xsd:complexType><xsd:sequence>
                                <xsd:element name="montantDH" type="xsd:double"/>
                            </xsd:sequence></xsd:complexType>
                        </xsd:element>

                        <xsd:element name="getCompte">
                            <xsd:complexType><xsd:sequence>
                                <xsd:element name="code" type="xsd:int"/>
                            </xsd:sequence></xsd:complexType>
                        </xsd:element>
                        <xsd:element name="getCompteResponse">
                            <xsd:complexType><xsd:sequence>
                                <xsd:element name="compte" type="tns:compteType"/>
                            </xsd:sequence></xsd:complexType>
                        </xsd:element>

                        <xsd:element name="listComptes">
                            <xsd:complexType/>
                        </xsd:element>
                        <xsd:element name="listComptesResponse">
                            <xsd:complexType><xsd:sequence>
                                <xsd:element name="comptes" type="tns:compteType" minOccurs="0" maxOccurs="unbounded"/>
                            </xsd:sequence></xsd:complexType>
                        </xsd:element>

                    </xsd:schema>
                </wsdl:types>

                <wsdl:message name="conversionEuroToDHRequest">
                    <wsdl:part name="parameters" element="tns:conversionEuroToDH"/>
                </wsdl:message>
                <wsdl:message name="conversionEuroToDHResponseMsg">
                    <wsdl:part name="parameters" element="tns:conversionEuroToDHResponse"/>
                </wsdl:message>

                <wsdl:message name="getCompteRequest">
                    <wsdl:part name="parameters" element="tns:getCompte"/>
                </wsdl:message>
                <wsdl:message name="getCompteResponseMsg">
                    <wsdl:part name="parameters" element="tns:getCompteResponse"/>
                </wsdl:message>

                <wsdl:message name="listComptesRequest">
                    <wsdl:part name="parameters" element="tns:listComptes"/>
                </wsdl:message>
                <wsdl:message name="listComptesResponseMsg">
                    <wsdl:part name="parameters" element="tns:listComptesResponse"/>
                </wsdl:message>

                <wsdl:portType name="BanqueServicePortType">
                    <wsdl:operation name="conversionEuroToDH">
                        <wsdl:input message="tns:conversionEuroToDHRequest"/>
                        <wsdl:output message="tns:conversionEuroToDHResponseMsg"/>
                    </wsdl:operation>
                    <wsdl:operation name="getCompte">
                        <wsdl:input message="tns:getCompteRequest"/>
                        <wsdl:output message="tns:getCompteResponseMsg"/>
                    </wsdl:operation>
                    <wsdl:operation name="listComptes">
                        <wsdl:input message="tns:listComptesRequest"/>
                        <wsdl:output message="tns:listComptesResponseMsg"/>
                    </wsdl:operation>
                </wsdl:portType>

                <wsdl:binding name="BanqueServiceBinding" type="tns:BanqueServicePortType">
                    <soap:binding transport="http://schemas.xmlsoap.org/soap/http" style="document"/>
                    <wsdl:operation name="conversionEuroToDH">
                        <soap:operation soapAction=""/>
                        <wsdl:input><soap:body use="literal"/></wsdl:input>
                        <wsdl:output><soap:body use="literal"/></wsdl:output>
                    </wsdl:operation>
                    <wsdl:operation name="getCompte">
                        <soap:operation soapAction=""/>
                        <wsdl:input><soap:body use="literal"/></wsdl:input>
                        <wsdl:output><soap:body use="literal"/></wsdl:output>
                    </wsdl:operation>
                    <wsdl:operation name="listComptes">
                        <soap:operation soapAction=""/>
                        <wsdl:input><soap:body use="literal"/></wsdl:input>
                        <wsdl:output><soap:body use="literal"/></wsdl:output>
                    </wsdl:operation>
                </wsdl:binding>

                <wsdl:service name="BanqueWS">
                    <wsdl:port name="BanqueServicePort" binding="tns:BanqueServiceBinding">
                        <soap:address location="http://localhost:9191/BanqueWS"/>
                    </wsdl:port>
                </wsdl:service>

            </wsdl:definitions>
            """;
}
