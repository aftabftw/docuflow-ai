package docuflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class DocuflowAiApplication {

	public static void main(String[] args) {
		SpringApplication.run(DocuflowAiApplication.class, args);
	}

}
