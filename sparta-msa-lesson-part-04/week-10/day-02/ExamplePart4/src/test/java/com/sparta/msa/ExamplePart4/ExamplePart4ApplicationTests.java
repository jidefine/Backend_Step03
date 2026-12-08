package com.sparta.msa.ExamplePart4;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class ExamplePart4ApplicationTests {

	@Autowired
	ProfileController profileController;

	@Test
	void devProfileUsesH2() throws Exception {
		Map<String, Object> info = profileController.info();

		assertThat(info.get("activeProfiles").toString()).isEqualTo("[]"); // 기본 프로필(dev) 사용
		assertThat(info.get("database")).isEqualTo("H2");
		assertThat(info.get("message").toString()).contains("dev");
	}
}
