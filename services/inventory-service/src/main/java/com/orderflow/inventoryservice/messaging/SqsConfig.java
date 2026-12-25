package com.orderflow.inventoryservice.messaging;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class SqsConfig {
    @Bean
    public SqsClient sqsClient(
            @Value("${AWS_ENDPOINT_URL:http://localhost:4566}") String endpoint, 
            @Value("${AWS_REGION:us-west-2}") String region) {
        return SqsClient.builder()
                .endpointOverride(URI.create(endpoint)) // Tells SDK where to send requests
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create("test", "test")))
                .build();
    }
}
