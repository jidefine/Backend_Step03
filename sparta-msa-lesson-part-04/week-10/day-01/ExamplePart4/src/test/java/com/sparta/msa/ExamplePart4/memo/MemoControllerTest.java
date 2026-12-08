package com.sparta.msa.ExamplePart4.memo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 교안 1일차 실습 "Spring Boot + MySQL 실행하기" 의 메모 저장 / 목록 조회 API 를 DB 컨테이너 없이(H2) 검증한다. */
@SpringBootTest
@AutoConfigureMockMvc
class MemoControllerTest {

	@Autowired
	MockMvc mockMvc;

	@Test
	void createAndListMemos() throws Exception {
		mockMvc.perform(post("/api/memos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"content\":\"첫 번째 메모\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.content").value("첫 번째 메모"));

		mockMvc.perform(get("/api/memos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].content").value("첫 번째 메모"));
	}
}
