package org.oneticket.payments.config

import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile

/** Temporary: proves the connection. Delete after the check. */
@Profile("rabbit-probe")
@Configuration
class RabbitProbe {
    @Bean
    fun probe(template: RabbitTemplate) = ApplicationRunner {
        template.convertAndSend("payments", "payment.probe", "hello")
    }
}