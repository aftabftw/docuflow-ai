package docuflow.config;

import docuflow.dto.DocumentAnswerResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RagRedisConfig {

    @Bean
    public RedisTemplate<String, DocumentAnswerResponse> ragRedisTemplate(RedisConnectionFactory connectionFactory) {

        JsonMapper mapper = JsonMapper.builder().build();

        JavaType responseType = mapper.getTypeFactory().constructType(DocumentAnswerResponse.class);

        JacksonJsonRedisSerializer<DocumentAnswerResponse> serializer = new JacksonJsonRedisSerializer<>(mapper, responseType);

        RedisTemplate<String, DocumentAnswerResponse> template = new RedisTemplate<>();

        template.setConnectionFactory(connectionFactory);

        template.setKeySerializer(new StringRedisSerializer());

        template.setValueSerializer(serializer);

        template.setHashKeySerializer(new StringRedisSerializer());

        template.setHashValueSerializer(serializer);

        template.afterPropertiesSet();

        return template;
    }
}