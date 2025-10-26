package com.apache_camel.apache_camel_demo;

import com.apache_camel.apache_camel_demo.config.ApiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication(scanBasePackages = {"com"})
@EnableConfigurationProperties(ApiProperties.class)
public class ApacheCamelDemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApacheCamelDemoApplication.class, args);
	}

}
