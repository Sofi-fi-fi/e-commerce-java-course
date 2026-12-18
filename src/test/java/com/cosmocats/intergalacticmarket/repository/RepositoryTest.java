package com.cosmocats.intergalacticmarket.repository;

import com.cosmocats.intergalacticmarket.PostgresTestConfiguration;
import com.cosmocats.intergalacticmarket.mapper.CategoryEntityMapperImpl;
import com.cosmocats.intergalacticmarket.mapper.CosmoCatEntityMapperImpl;
import com.cosmocats.intergalacticmarket.mapper.OrderEntityMapperImpl;
import com.cosmocats.intergalacticmarket.mapper.ProductEntityMapperImpl;
import com.cosmocats.intergalacticmarket.repository.impl.JpaCategoryRepository;
import com.cosmocats.intergalacticmarket.repository.impl.JpaCosmoCatRepository;
import com.cosmocats.intergalacticmarket.repository.impl.JpaOrderRepository;
import com.cosmocats.intergalacticmarket.repository.impl.JpaProductRepository;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.liquibase.autoconfigure.LiquibaseAutoConfiguration;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest
@ImportAutoConfiguration(LiquibaseAutoConfiguration.class)
@Import({
        PostgresTestConfiguration.class,
        JpaCategoryRepository.class,
        JpaProductRepository.class,
        JpaOrderRepository.class,
        JpaCosmoCatRepository.class,
        CategoryEntityMapperImpl.class,
        ProductEntityMapperImpl.class,
        OrderEntityMapperImpl.class,
        CosmoCatEntityMapperImpl.class
})
public @interface RepositoryTest {
}
