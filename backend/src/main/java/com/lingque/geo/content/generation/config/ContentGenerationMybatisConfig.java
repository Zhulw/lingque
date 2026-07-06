package com.lingque.geo.content.generation.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.lingque.geo.content.generation.mapper")
public class ContentGenerationMybatisConfig {
}
