package docuflow.config;

import docuflow.dto.DocumentResponse;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {

        JsonMapper mapper = JsonMapper.builder().build();

        JavaType listType = mapper.getTypeFactory().constructCollectionType(List.class, DocumentResponse.class);

        JacksonJsonRedisSerializer<List<DocumentResponse>> serializer = new JacksonJsonRedisSerializer<>(mapper, listType);

        RedisCacheConfiguration configuration = RedisCacheConfiguration.defaultCacheConfig()
                                                                        .entryTtl(Duration.ofMinutes(10))
                                                                        .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));

        return RedisCacheManager.builder(connectionFactory).cacheDefaults(configuration)
                .build();
    }
}