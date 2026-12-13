package com.catalog.read.config;

import com.catalog.read.messaging.CatalogMessaging;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange catalogExchange() {
        return new TopicExchange(CatalogMessaging.EXCHANGE, true, false);
    }

    @Bean
    public Queue productEventsQueue() {
        return new Queue(CatalogMessaging.QUEUE, true);
    }

    @Bean
    public Binding productEventsBinding(Queue productEventsQueue, TopicExchange catalogExchange) {
        return BindingBuilder.bind(productEventsQueue)
                .to(catalogExchange)
                .with(CatalogMessaging.RK_PRODUCT_PATTERN);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory, MessageConverter converter) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(converter);
        return factory;
    }
}
