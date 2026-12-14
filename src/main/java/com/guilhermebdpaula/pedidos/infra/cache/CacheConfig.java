package com.guilhermebdpaula.pedidos.infra.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.guilhermebdpaula.pedidos.web.PedidoResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

@Configuration
public class CacheConfig {

    public static final String PEDIDOS = "pedidos";

    @Bean
    RedisCacheManagerBuilderCustomizer pedidosCache(ObjectMapper objectMapper,
                                                    @Value("${app.cache.ttl}") Duration ttl) {
        var serializer = new Jackson2JsonRedisSerializer<>(objectMapper, PedidoResponse.class);
        var config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(ttl)
                .disableCachingNullValues()
                .serializeValuesWith(SerializationPair.fromSerializer(serializer));
        return builder -> builder.transactionAware().withCacheConfiguration(PEDIDOS, config);
    }
}
