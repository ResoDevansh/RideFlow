package com.rideflow.trip.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic rideRequestedTopic() {
        return TopicBuilder.name("ride.requested").partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic driverMatchedTopic() {
        return TopicBuilder.name("driver.matched").partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic tripStateChangedTopic() {
        return TopicBuilder.name("trip.state.changed").partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentCompletedTopic() {
        return TopicBuilder.name("payment.completed").partitions(3).replicas(1).build();
    }
}
