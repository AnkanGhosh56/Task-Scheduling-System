package com.infosys.notficationservice;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NotficationServiceApplication {
	public static void main(String[] args) {
		// Force TLSv1.2 and disable SSL certificate validation (for local dev only)
		System.setProperty("jdk.tls.client.protocols", "TLSv1.2");
		System.setProperty("mail.smtp.ssl.protocols", "TLSv1.2");

		disableSSLVerification();

		SpringApplication.run(NotficationServiceApplication.class, args);
		System.out.println("✅ NotficationServiceApplication started successfully!");
	}

	// Helper method to trust all SSL certificates (local dev fix)
	private static void disableSSLVerification() {
		try {
			TrustManager[] trustAllCerts = new TrustManager[]{
					new X509TrustManager() {
						public X509Certificate[] getAcceptedIssuers() { return null; }
						public void checkClientTrusted(X509Certificate[] certs, String authType) { }
						public void checkServerTrusted(X509Certificate[] certs, String authType) { }
					}
			};

			SSLContext sc = SSLContext.getInstance("TLS");
			sc.init(null, trustAllCerts, new java.security.SecureRandom());
			SSLContext.setDefault(sc);

			System.out.println("⚠️ SSL verification disabled for local development.");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	/*public static void main(String[] args) {
		SpringApplication.run(NotficationServiceApplication.class, args);
	}*/

}
