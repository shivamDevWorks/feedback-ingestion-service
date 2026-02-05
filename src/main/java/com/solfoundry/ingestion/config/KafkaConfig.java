package com.solfoundry.ingestion.config;

import com.solfoundry.ingestion.messaging.IngestionRequest;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.Map;

@Configuration
@EnableKafka
public class KafkaConfig {

  @Bean
  public NewTopic ingestionTopic(@Value("${app.kafka.topic}") String topic) {
    return TopicBuilder.name(topic).partitions(6).replicas(1).build();
  }

  @Bean
  public org.springframework.kafka.support.converter.RecordMessageConverter recordMessageConverter() {
    // Ensures JsonDeserializer trusts our package for record types.
    var converter = new org.springframework.kafka.support.converter.StringJsonMessageConverter();
    return converter;
  }

  @Bean
  public org.springframework.kafka.core.ProducerFactory<String, IngestionRequest> producerFactory(
      org.springframework.boot.autoconfigure.kafka.KafkaProperties properties
  ) {
    var props = properties.buildProducerProperties(null);
    props.put(JsonSerializer.ADD_TYPE_INFO_HEADERS, false);
    return new org.springframework.kafka.core.DefaultKafkaProducerFactory<>(props, new org.apache.kafka.common.serialization.StringSerializer(), new JsonSerializer<>());
  }

  @Bean
  public KafkaTemplate<String, IngestionRequest> kafkaTemplate(org.springframework.kafka.core.ProducerFactory<String, IngestionRequest> pf) {
    return new KafkaTemplate<>(pf);
  }

  @Bean
  public org.springframework.kafka.core.ConsumerFactory<String, IngestionRequest> consumerFactory(
      org.springframework.boot.autoconfigure.kafka.KafkaProperties properties
  ) {
    var props = properties.buildConsumerProperties(null);
    var deserializer = new JsonDeserializer<>(IngestionRequest.class);
    deserializer.addTrustedPackages("com.solfoundry.ingestion.*");
    return new org.springframework.kafka.core.DefaultKafkaConsumerFactory<>(props, new org.apache.kafka.common.serialization.StringDeserializer(), deserializer);
  }

  @Bean
  public org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory<String, IngestionRequest> kafkaListenerContainerFactory(
      org.springframework.kafka.core.ConsumerFactory<String, IngestionRequest> cf
  ) {
    var factory = new org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory<String, IngestionRequest>();
    factory.setConsumerFactory(cf);
    factory.setConcurrency(3);
    return factory;
  }
}
