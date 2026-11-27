package com.cdi.amigooculto.build;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * TASK-006 (O1/T9, MASVS-NETWORK-1): reprova manifesto mesclado que declare INTERNET.
 *
 * Fonte unica: o `verificarSemInternet` do Gradle a executa como programa (java VerificarSemInternet.java
 * dir...) e `VerificarSemInternetTest` a compila como fonte de teste e a exercita com manifestos de fixture.
 * Sem dependencia fora do JDK, para nao ampliar a cadeia de suprimentos do build.
 */
public final class VerificarSemInternet {
    public static final String INTERNET = "android.permission.INTERNET";
    private static final String NS_ANDROID = "http://schemas.android.com/apk/res/android";

    private VerificarSemInternet() {
    }

    /** Nomes de permissao pedidos por uses-permission e uses-permission-sdk-23. */
    public static List<String> permissoes(Path manifesto) throws Exception {
        DocumentBuilderFactory fabrica = DocumentBuilderFactory.newInstance();
        fabrica.setNamespaceAware(true);
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document documento = fabrica.newDocumentBuilder().parse(manifesto.toFile());
        List<String> nomes = new ArrayList<>();
        for (String tag : new String[] {"uses-permission", "uses-permission-sdk-23"}) {
            NodeList lista = documento.getElementsByTagName(tag);
            for (int i = 0; i < lista.getLength(); i++) {
                Element elemento = (Element) lista.item(i);
                nomes.add(elemento.getAttributeNS(NS_ANDROID, "name"));
            }
        }
        return nomes;
    }

    /** Violacoes de um manifesto: uma linha por declaracao de INTERNET. Lista vazia = aprovado. */
    public static List<String> violacoes(Path manifesto) throws Exception {
        List<String> violacoes = new ArrayList<>();
        for (String nome : permissoes(manifesto)) {
            if (INTERNET.equals(nome)) {
                violacoes.add(manifesto + ": declara " + nome);
            }
        }
        return violacoes;
    }

    /** Todos os AndroidManifest.xml sob os diretorios; falha se nao achar nenhum (nunca aprova no vazio). */
    public static List<Path> manifestosEm(List<Path> diretorios) throws IOException {
        List<Path> achados = new ArrayList<>();
        for (Path diretorio : diretorios) {
            if (!Files.isDirectory(diretorio)) {
                throw new IOException("diretorio de manifesto mesclado inexistente: " + diretorio);
            }
            try (Stream<Path> arquivos = Files.walk(diretorio)) {
                List<Path> daqui = arquivos
                    .filter(p -> p.getFileName().toString().equals("AndroidManifest.xml"))
                    .collect(Collectors.toList());
                if (daqui.isEmpty()) {
                    throw new IOException("nenhum AndroidManifest.xml sob " + diretorio);
                }
                achados.addAll(daqui);
            }
        }
        return achados;
    }

    public static void main(String[] argumentos) throws Exception {
        List<Path> diretorios = new ArrayList<>();
        for (String argumento : argumentos) {
            diretorios.add(Paths.get(argumento));
        }
        List<String> violacoes = new ArrayList<>();
        for (Path manifesto : manifestosEm(diretorios)) {
            violacoes.addAll(violacoes(manifesto));
        }
        if (!violacoes.isEmpty()) {
            for (String violacao : violacoes) {
                System.err.println("verificarSemInternet: " + violacao);
            }
            System.exit(1);
        }
        System.out.println("verificarSemInternet: nenhum manifesto mesclado declara INTERNET");
    }
}
