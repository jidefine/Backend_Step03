package com.sparta.msa.ExamplePart4;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;

/** 같은 이미지라도 어떤 프로필로 실행했는지에 따라 설정이 달라지는 것을 확인한다. */
@RestController
public class ProfileController {

	private final Environment environment;
	private final DataSource dataSource;

	@Value("${app.message}")
	private String message;

	public ProfileController(Environment environment, DataSource dataSource) {
		this.environment = environment;
		this.dataSource = dataSource;
	}

	@GetMapping("/")
	public Map<String, Object> info() throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			return Map.of(
					"message", message,
					"activeProfiles", Arrays.asList(environment.getActiveProfiles()),
					"database", connection.getMetaData().getDatabaseProductName());
		}
	}
}
