package org.oneticket.payments.config

import org.springframework.amqp.core.TopicExchange
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

/** The exchange of events.md: topic, durable, kept when the broker restarts. */
@Configuration
@EnableScheduling
class RabbitConfig {
    @Bean
    fun paymentsExchange() = TopicExchange("payments", true, false)
}