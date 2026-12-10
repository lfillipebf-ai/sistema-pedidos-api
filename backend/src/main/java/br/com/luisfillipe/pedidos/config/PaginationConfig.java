package br.com.luisfillipe.pedidos.config;
import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;import org.springframework.data.web.config.PageableHandlerMethodArgumentResolverCustomizer;
@Configuration public class PaginationConfig {
 @Bean PageableHandlerMethodArgumentResolverCustomizer paginationCustomizer(){return resolver->{resolver.setMaxPageSize(100);resolver.setOneIndexedParameters(false);};}
}
